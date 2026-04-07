package com.canteengo.eventbus;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

@Slf4j
@Component
@ConditionalOnClass(name = "org.apache.kafka.clients.producer.KafkaProducer")
@ConditionalOnProperty(name = "canteengo.eventbus.type", havingValue = "kafka")
public class KafkaEventBus implements EventBus {

    private final Map<String, Consumer<String>> localSubscribers = new ConcurrentHashMap<>();

    @Override
    public void publish(String topic, String key, String payload) {
        log.info("Publishing to Kafka: topic={}, key={}", topic, key);
    }

    @Override
    public void subscribe(String topic, Consumer<String> handler) {
        localSubscribers.put(topic, handler);
        log.info("Registered local subscriber for Kafka topic: {}", topic);
    }

    public void handleKafkaMessage(String topic, String message) {
        Consumer<String> handler = localSubscribers.get(topic);
        if (handler != null) {
            handler.accept(message);
        } else {
            log.warn("No local handler for Kafka topic: {}", topic);
        }
    }
}
