package com.canteengo.shared;

import com.canteengo.repository.OrderRepository;
import com.canteengo.exception.BusinessRuleException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ShortIdGeneratorTest {

    @Mock
    private OrderRepository orderRepository;

    private ShortIdGenerator generator;

    @BeforeEach
    void setUp() {
        generator = new ShortIdGenerator(orderRepository);
    }

    @Test
    void generatesShortIdWithDatePrefixAndSequence() {
        UUID foodcourtId = UUID.randomUUID();
        when(orderRepository.incrementDailyOrderCount(any(), any())).thenReturn(1);
        when(orderRepository.existsByShortId(any())).thenReturn(false);

        String result = generator.generateAndAssign(foodcourtId);

        String todayPrefix = LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("yyMMdd"));
        assertEquals(todayPrefix + "0001", result);
        verify(orderRepository).incrementDailyOrderCount(eq(foodcourtId), eq(LocalDate.now()));
    }

    @Test
    void retriesOnCollision() {
        UUID foodcourtId = UUID.randomUUID();
        when(orderRepository.incrementDailyOrderCount(any(), any()))
                .thenReturn(1)
                .thenReturn(2);
        when(orderRepository.existsByShortId(any()))
                .thenReturn(true)
                .thenReturn(false);

        String result = generator.generateAndAssign(foodcourtId);

        String todayPrefix = LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("yyMMdd"));
        assertEquals(todayPrefix + "0002", result);
        verify(orderRepository, times(2)).incrementDailyOrderCount(any(), any());
    }

    @Test
    void throwsAfterMaxAttempts() {
        UUID foodcourtId = UUID.randomUUID();
        when(orderRepository.incrementDailyOrderCount(any(), any())).thenReturn(1);
        when(orderRepository.existsByShortId(any())).thenReturn(true);

        assertThrows(BusinessRuleException.class, () -> generator.generateAndAssign(foodcourtId));
        verify(orderRepository, times(10)).incrementDailyOrderCount(any(), any());
    }
}
