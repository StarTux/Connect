package com.winthier.connect;

import com.cavetale.core.connect.KeyValueStore;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;
import redis.clients.jedis.Jedis;

final class RedisKeyValueStore implements KeyValueStore {
    @Override
    public String get(final String key) {
        return Redis.get(key);
    }

    @Override
    public void getAsync(final String key, final BiConsumer<String, RuntimeException> callback) {
        runAsync(() -> get(key), callback);
    }

    @Override
    public void set(final String key, final String value, final long expirySeconds) {
        if (expirySeconds < 0L) {
            throw new IllegalArgumentException("Expiry seconds must be nonnegative");
        }
        try (Jedis jedis = Redis.getJedis()) {
            if (expirySeconds == 0L) {
                jedis.set(key, value);
            } else {
                jedis.setex(key, expirySeconds, value);
            }
        }
    }

    @Override
    public void setAsync(final String key, final String value, final long expirySeconds, final Consumer<RuntimeException> callback) {
        runAsync(() -> {
                set(key, value, expirySeconds);
                return null;
            }, (ignored, failure) -> callback.accept(failure));
    }

    private static <T> void runAsync(final Supplier<T> operation, final BiConsumer<T, RuntimeException> callback) {
        Thread.startVirtualThread(() -> {
                final T result;
                try {
                    result = operation.get();
                } catch (RuntimeException failure) {
                    callback.accept(null, failure);
                    return;
                }
                callback.accept(result, null);
            });
    }
}
