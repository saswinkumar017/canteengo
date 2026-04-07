package com.canteengo.eventbus;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

@Slf4j
@Component
public class InMemoryEventBus implements EventBus {

    private final ApplicationEventPublisher springPublisher;
    private final Map<String, Consumer<String>> subscribers = new ConcurrentHashMap<>();

    public InMemoryEventBus(ApplicationEventPublisher springPublisher) {
        this.springPublisher = springPublisher;
    }

    @Override
    public void publish(String topic, String key, String payload) {
        log.debug("Publishing event: topic={}, key={}", topic, key);
        Consumer<String> handler = subscribers.get(topic);
        if (handler != null) {
            handler.accept(payload);
        } else {
            log.warn("No subscriber for topic: {}", topic);
        }
    }

    @Override
    public void subscribe(String topic, Consumer<String> handler) {
        subscribers.put(topic, handler);
        log.info("Subscribed to topic: {}", topic);
    }
}
