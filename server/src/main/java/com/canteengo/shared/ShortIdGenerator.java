package com.canteengo.shared;

import com.canteengo.repository.OrderRepository;
import com.canteengo.exception.BusinessRuleException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ShortIdGenerator {

    private final OrderRepository orderRepository;

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyMMdd");
    private static final int MAX_ATTEMPTS = 10;

    public String generateAndAssign(UUID foodcourtId) {
        LocalDate today = LocalDate.now();
        String datePrefix = today.format(DATE_FORMAT);

        int sequence = incrementSequence(foodcourtId, today);
        String shortId = datePrefix + String.format("%04d", sequence);

        int attempts = 0;
        while (orderRepository.existsByShortId(shortId) && attempts < MAX_ATTEMPTS) {
            sequence = incrementSequence(foodcourtId, today);
            shortId = datePrefix + String.format("%04d", sequence);
            attempts++;
        }

        if (attempts >= MAX_ATTEMPTS) {
            throw new BusinessRuleException("Failed to generate unique short ID after " + MAX_ATTEMPTS + " attempts");
        }

        return shortId;
    }

    private int incrementSequence(UUID foodcourtId, LocalDate date) {
        return orderRepository.incrementDailyOrderCount(foodcourtId, date);
    }
}
