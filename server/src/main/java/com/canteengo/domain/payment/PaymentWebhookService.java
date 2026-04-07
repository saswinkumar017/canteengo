package com.canteengo.domain.payment;

public interface PaymentWebhookService {
    void handleWebhook(String webhookBody, String signature);
}
