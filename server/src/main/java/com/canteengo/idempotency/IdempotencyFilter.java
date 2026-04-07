package com.canteengo.idempotency;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 2)
@RequiredArgsConstructor
public class IdempotencyFilter extends OncePerRequestFilter {

    private static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";
    private static final Set<String> PROTECTED_METHODS = Set.of("POST", "PUT", "PATCH");
    private static final Set<String> PROTECTED_PATHS = Set.of(
            "/api/v1/orders",
            "/api/v1/orders/app",
            "/api/v1/orders/pos",
            "/api/v1/payments/verify"
    );

    private final IdempotencyKeyRepository idempotencyKeyRepository;
    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                     FilterChain filterChain) throws ServletException, IOException {
        if (!shouldProcess(request)) {
            filterChain.doFilter(request, response);
            return;
        }

        String idempotencyKey = request.getHeader(IDEMPOTENCY_KEY_HEADER);
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            filterChain.doFilter(request, response);
            return;
        }

        ContentCachingRequestWrapper wrappedRequest = new ContentCachingRequestWrapper(request);
        ContentCachingResponseWrapper wrappedResponse = new ContentCachingResponseWrapper(response);

        String userId = request.getHeader("X-User-Id");
        String requestBody = new String(wrappedRequest.getContentAsByteArray(), StandardCharsets.UTF_8);
        String endpoint = request.getRequestURI();

        IdempotencyResult result = tryAcquireIdempotency(idempotencyKey, endpoint, userId, requestBody);

        if (result == IdempotencyResult.ALREADY_COMPLETED) {
            replayCompletedResponse(idempotencyKey, wrappedResponse);
            return;
        }

        if (result == IdempotencyResult.STILL_PROCESSING) {
            log.warn("Idempotency key still processing: key={}", idempotencyKey);
            wrappedResponse.setStatus(409);
            wrappedResponse.setContentType("application/json");
            wrappedResponse.getWriter().write(
                    "{\"error\":\"Conflict\",\"message\":\"Request with this idempotency key is still being processed. Retry after a few seconds.\"}");
            wrappedResponse.copyBodyToResponse();
            return;
        }

        filterChain.doFilter(wrappedRequest, wrappedResponse);

        if (wrappedResponse.getStatus() >= 200 && wrappedResponse.getStatus() < 300) {
            byte[] responseBody = wrappedResponse.getContentAsByteArray();
            String body = new String(responseBody, StandardCharsets.UTF_8);

            int updated = idempotencyKeyRepository.markCompleted(
                    idempotencyKey, body, wrappedResponse.getStatus(), LocalDateTime.now());

            if (updated == 0) {
                log.warn("Idempotency record disappeared during processing: key={}", idempotencyKey);
            }
        } else {
            idempotencyKeyRepository.findByKeyValue(idempotencyKey).ifPresent(key -> {
                key.setStatus("FAILED");
                key.setErrorMessage("HTTP " + wrappedResponse.getStatus());
                idempotencyKeyRepository.save(key);
            });
        }

        wrappedResponse.copyBodyToResponse();
    }

    private IdempotencyResult tryAcquireIdempotency(String key, String endpoint,
                                                     String userId, String requestBody) {
        UUID newId = UUID.randomUUID();
        int inserted = idempotencyKeyRepository.insertIfNotExists(
                newId, key, endpoint, userId, requestBody, LocalDateTime.now());

        if (inserted > 0) {
            return IdempotencyResult.ACQUIRED;
        }

        var existing = idempotencyKeyRepository.findByKeyValue(key);
        if (existing.isPresent()) {
            IdempotencyKey ik = existing.get();
            if (ik.isCompleted()) {
                return IdempotencyResult.ALREADY_COMPLETED;
            }
            if (ik.isProcessing()) {
                return IdempotencyResult.STILL_PROCESSING;
            }
            if ("FAILED".equals(ik.getStatus())) {
                return IdempotencyResult.ALREADY_COMPLETED;
            }
        }

        return IdempotencyResult.ACQUIRED;
    }

    private void replayCompletedResponse(String key, ContentCachingResponseWrapper wrappedResponse)
            throws IOException {
        var existing = idempotencyKeyRepository.findByKeyValue(key);
        if (existing.isPresent() && existing.get().getResponseBody() != null) {
            log.info("Idempotent replay: key={}", key);
            wrappedResponse.setStatus(existing.get().getHttpStatus());
            wrappedResponse.setContentType("application/json");
            wrappedResponse.getWriter().write(existing.get().getResponseBody());
            wrappedResponse.copyBodyToResponse();
        } else {
            wrappedResponse.setStatus(500);
            wrappedResponse.setContentType("application/json");
            wrappedResponse.getWriter().write(
                    "{\"error\":\"Internal Server Error\",\"message\":\"Idempotency record corrupted.\"}");
            wrappedResponse.copyBodyToResponse();
        }
    }

    private boolean shouldProcess(HttpServletRequest request) {
        if (!PROTECTED_METHODS.contains(request.getMethod())) {
            return false;
        }
        String path = request.getRequestURI();
        return PROTECTED_PATHS.stream().anyMatch(path::startsWith);
    }

    private enum IdempotencyResult {
        ACQUIRED,
        ALREADY_COMPLETED,
        STILL_PROCESSING
    }
}
