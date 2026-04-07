package com.canteengo.eventbus;

import java.util.function.Consumer;

public interface EventBus {

    void publish(String topic, String key, String payload);

    void subscribe(String topic, Consumer<String> handler);

    default void publish(String topic, String payload) {
        publish(topic, null, payload);
    }
}
