package com.ordersservice.domain.order.cache;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.ordersservice.domain.order.dto.OrderDetailResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.function.Function;

@Slf4j
@Component
public class OrderCache {
    private static final String KEY_PREFIX = "orders:order:v1:";

    private final Cache<String, OrderDetailResponse> local;
    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;
    private final Duration redisTtl;

    public OrderCache(StringRedisTemplate redis, ObjectMapper objectMapper,
                      @Value("${order.cache.l1-ttl:30s}") Duration localTtl,
                      @Value("${order.cache.l1-maximum-size:10000}") long maximumSize,
                      @Value("${order.cache.l2-ttl:10m}") Duration redisTtl) {
        this.redis = redis;
        this.objectMapper = objectMapper;
        this.redisTtl = redisTtl;
        this.local = Caffeine.newBuilder()
                .expireAfterWrite(localTtl)
                .maximumSize(maximumSize)
                .build();
    }

    public OrderDetailResponse get(String orderId, Function<String, OrderDetailResponse> loader) {
        return local.get(orderId, id -> {
            var cached = readRedis(id);
            if (cached != null) {
                return cached;
            }
            var order = loader.apply(id);
            if (order != null) {
                writeRedis(id, order);
            }
            return order;
        });
    }

    private OrderDetailResponse readRedis(String orderId) {
        try {
            String json = redis.opsForValue().get(KEY_PREFIX + orderId);
            if (json == null) {
                return null;
            }
            var order = objectMapper.readValue(json, OrderDetailResponse.class);
            if (order != null && orderId.equals(order.orderId()) && order.memberId() != null) {
                return order;
            }
            log.warn("주문 캐시 식별자 오류 orderId={}", orderId);
        } catch (JsonProcessingException | RuntimeException ex) {
            log.warn("주문 캐시 조회 실패 orderId={} cause={}", orderId, ex.getClass().getSimpleName());
        }
        return null;
    }

    private void writeRedis(String orderId, OrderDetailResponse order) {
        try {
            redis.opsForValue().set(KEY_PREFIX + orderId, objectMapper.writeValueAsString(order), redisTtl);
        } catch (JsonProcessingException | RuntimeException ex) {
            log.warn("주문 캐시 저장 실패 orderId={} cause={}", orderId, ex.getClass().getSimpleName());
        }
    }

    public void evict(String orderId) {
        try {
            redis.delete(KEY_PREFIX + orderId);
        } catch (RuntimeException ex) {
            log.warn("주문 캐시 삭제 실패 orderId={}", orderId, ex);
        } finally {
            local.invalidate(orderId);
        }
    }
}
