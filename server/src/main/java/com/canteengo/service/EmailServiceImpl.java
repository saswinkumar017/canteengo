package com.canteengo.service;

import com.canteengo.event.OrderPaymentSuccessEvent;
import com.canteengo.model.entity.Order;
import com.canteengo.model.entity.OrderItem;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;

    @Value("${canteengo.mail.from}")
    private String fromAddress;

    @Value("${canteengo.app.base-url}")
    private String baseUrl;

    @Override
    @Async("emailExecutor")
    public void sendOrderConfirmation(Order order, List<OrderItem> items) {
        if (order.getUser() == null || order.getUser().getEmail() == null) {
            log.debug("Skipping email: no user or email for order {}", order.getId());
            return;
        }

        OrderPaymentSuccessEvent event = OrderPaymentSuccessEvent.from(order, items);
        sendWithRetry(event);
    }

    @Override
    @Async("emailExecutor")
    public void sendOrderConfirmation(OrderPaymentSuccessEvent event) {
        sendWithRetry(event);
    }

    @Retryable(
            retryFor = {Exception.class},
            maxAttempts = 3,
            backoff = @Backoff(delay = 2000, multiplier = 2)
    )
    private void sendWithRetry(OrderPaymentSuccessEvent event) {
        if (event.userEmail() == null) {
            log.debug("Skipping email: no user email for order {}", event.orderId());
            return;
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromAddress);
            helper.setTo(event.userEmail());
            helper.setSubject("Order Confirmed - " + event.shortId() + " at " + event.foodcourtName());

            String html = buildOrderConfirmationHtml(event);
            helper.setText(html, true);

            mailSender.send(message);
            log.info("Order confirmation email sent: orderId={}, email={}", event.orderId(), event.userEmail());
        } catch (MessagingException e) {
            log.error("Failed to send order confirmation email: orderId={}, error={}", event.orderId(), e.getMessage(), e);
            throw new RuntimeException("Email send failed for order " + event.orderId(), e);
        }
    }

    private String buildOrderConfirmationHtml(OrderPaymentSuccessEvent event) {
        String itemsHtml = event.items().stream()
                .map(item -> String.format("""
                    <tr>
                        <td style="padding:8px;border-bottom:1px solid #eee">%s</td>
                        <td style="padding:8px;border-bottom:1px solid #eee;text-align:center">%d</td>
                        <td style="padding:8px;border-bottom:1px solid #eee;text-align:right">₹%s</td>
                        <td style="padding:8px;border-bottom:1px solid #eee;text-align:right">₹%s</td>
                    </tr>
                    """, item.foodName(), item.quantity(), item.unitPrice(), item.subtotal()))
                .collect(Collectors.joining());

        return """
            <!DOCTYPE html>
            <html>
            <body style="font-family:Arial,sans-serif;max-width:600px;margin:0 auto;padding:20px;color:#333">
                <div style="background:#4CAF50;padding:20px;color:white;text-align:center;border-radius:8px 8px 0 0">
                    <h1 style="margin:0">Order Confirmed!</h1>
                </div>
                <div style="background:#f9f9f9;padding:20px;border:1px solid #ddd;border-top:none;border-radius:0 0 8px 8px">
                    <p>Hi %s,</p>
                    <p>Your order has been confirmed and is being prepared.</p>
                    <div style="background:white;padding:15px;border-radius:4px;margin:15px 0;border:1px solid #eee">
                        <p style="margin:0 0 10px"><strong>Order ID:</strong> %s</p>
                        <p style="margin:0 0 10px"><strong>Foodcourt:</strong> %s</p>
                    </div>
                    <table style="width:100%%;border-collapse:collapse;margin:15px 0">
                        <thead>
                            <tr style="background:#eee">
                                <th style="padding:8px;text-align:left">Item</th>
                                <th style="padding:8px;text-align:center">Qty</th>
                                <th style="padding:8px;text-align:right">Price</th>
                                <th style="padding:8px;text-align:right">Subtotal</th>
                            </tr>
                        </thead>
                        <tbody>
                            %s
                        </tbody>
                        <tfoot>
                            <tr>
                                <td colspan="3" style="padding:8px;text-align:right"><strong>Total:</strong></td>
                                <td style="padding:8px;text-align:right"><strong>₹%s</strong></td>
                            </tr>
                        </tfoot>
                    </table>
                    <p style="color:#666;font-size:14px">Show your order ID at the counter when picking up.</p>
                </div>
            </body>
            </html>
            """.formatted(
                event.userName() != null ? event.userName() : "Customer",
                event.shortId(),
                event.foodcourtName(),
                itemsHtml,
                event.totalAmount()
        );
    }
}
