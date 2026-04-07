package com.canteengo.listener;

import com.canteengo.event.OrderPaymentSuccessEvent;
import com.canteengo.service.EmailService;
import com.canteengo.service.FailedEventRetryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderPaymentSuccessListener {

    private final EmailService emailService;
    private final FailedEventRetryService failedEventRetryService;

    @Async("eventExecutor")
    @EventListener
    public void handleOrderPaymentSuccess(OrderPaymentSuccessEvent event) {
        log.info("Processing payment success event: orderId={}, shortId={}", event.orderId(), event.shortId());

        if (event.userEmail() == null) {
            log.debug("Skipping email: no user email for order {}", event.orderId());
            return;
        }

        try {
            emailService.sendOrderConfirmation(event);
            log.info("Order confirmation email sent: orderId={}, email={}", event.orderId(), event.userEmail());
        } catch (Exception e) {
            log.error("Failed to send order confirmation email, queuing for retry: orderId={}, error={}",
                    event.orderId(), e.getMessage(), e);
            failedEventRetryService.queueForRetry(event, e.getMessage());
        }
    }
}
