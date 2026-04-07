package com.canteengo.service;

import com.canteengo.event.OrderPaymentSuccessEvent;
import com.canteengo.model.entity.FailedEvent;
import com.canteengo.repository.FailedEventRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@EnableScheduling
public class FailedEventRetryService {

    private final FailedEventRepository failedEventRepository;
    private final EmailService emailService;
    private final ObjectMapper objectMapper;

    @Async("emailExecutor")
    public void queueForRetry(OrderPaymentSuccessEvent event, String error) {
        try {
            String payload = objectMapper.writeValueAsString(event);
            FailedEvent failedEvent = FailedEvent.builder()
                    .eventType("ORDER_PAYMENT_SUCCESS_EMAIL")
                    .payload(payload)
                    .retryCount(0)
                    .maxRetries(5)
                    .lastError(error != null ? error : "Unknown error")
                    .nextRetryAt(LocalDateTime.now().plusMinutes(1))
                    .build();
            failedEventRepository.save(failedEvent);
            log.info("Queued failed event for retry: eventType={}, error={}",
                    failedEvent.getEventType(), error);
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize event for DLQ: {}", e.getMessage());
        }
    }

    @Scheduled(fixedDelay = 60000)
    @Transactional
    public void processRetryQueue() {
        List<FailedEvent> retryable = failedEventRepository.findRetryableEvents(LocalDateTime.now());
        if (retryable.isEmpty()) {
            return;
        }

        log.info("Processing {} failed events from DLQ", retryable.size());

        for (FailedEvent event : retryable) {
            try {
                if ("ORDER_PAYMENT_SUCCESS_EMAIL".equals(event.getEventType())) {
                    OrderPaymentSuccessEvent paymentEvent = objectMapper.readValue(
                            event.getPayload(), OrderPaymentSuccessEvent.class);
                    emailService.sendOrderConfirmation(paymentEvent);
                }

                event.setResolved(true);
                event.setResolvedAt(LocalDateTime.now());
                failedEventRepository.save(event);
                log.info("Successfully retried event: id={}, type={}", event.getId(), event.getEventType());

            } catch (Exception e) {
                event.setRetryCount(event.getRetryCount() + 1);
                event.setLastError(e.getMessage());

                if (event.getRetryCount() >= event.getMaxRetries()) {
                    log.error("Event exhausted all retries: id={}, type={}", event.getId(), event.getEventType());
                } else {
                    long backoffMinutes = (long) Math.pow(2, event.getRetryCount());
                    event.setNextRetryAt(LocalDateTime.now().plusMinutes(backoffMinutes));
                }

                failedEventRepository.save(event);
            }
        }
    }
}
