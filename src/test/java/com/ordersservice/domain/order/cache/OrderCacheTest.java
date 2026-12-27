package com.ordersservice.domain.order.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.ordersservice.domain.order.dto.OrderDetailResponse;
import com.ordersservice.domain.order.entity.OrderStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class OrderCacheTest {

    private static final String KEY = "orders:order:v1:o1";

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
    private final StringRedisTemplate redis = mock(StringRedisTemplate.class);
    @SuppressWarnings("unchecked")
    private final ValueOperations<String, String> values = mock(ValueOperations.class);
    private final AtomicInteger loads = new AtomicInteger();
    private final Function<String, OrderDetailResponse> loader = id -> {
        loads.incrementAndGet();
        return order(id);
    };
    private OrderCache cache;

    @BeforeEach
    void setUp() {
        when(redis.opsForValue()).thenReturn(values);
        cache = new OrderCache(redis, objectMapper, Duration.ofMinutes(1), 100, Duration.ofMinutes(10));
    }

    private static OrderDetailResponse order(String id) {
        return new OrderDetailResponse(id, 1L, OrderStatus.ORDER_PENDING, 2000L, null, "홍길동", "010", "12345",
                "서울", "101호", LocalDateTime.of(2026, 1, 1, 12, 0),
                List.of(new OrderDetailResponse.Item(1L, 10L, 100L, "상품A", 7L, "판매자", 1000L, 2L,
                        OrderStatus.ORDER_PENDING)));
    }

    @Test
    @DisplayName("모두 miss 면 DB 를 조회해 Redis 에 TTL 과 함께 저장하고, 다음 조회는 L1 에서 반환한다")
    void missThenLocalHit() throws Exception {
        assertThat(cache.get("o1", loader)).isEqualTo(order("o1"));
        assertThat(cache.get("o1", loader)).isEqualTo(order("o1"));

        assertThat(loads).hasValue(1);
        verify(values, times(1)).get(KEY);
        verify(values).set(KEY, objectMapper.writeValueAsString(order("o1")), Duration.ofMinutes(10));
    }

    @Test
    @DisplayName("Redis hit 이면 DB 를 조회하지 않고 L1 에 적재한다")
    void redisHit() throws Exception {
        when(values.get(KEY)).thenReturn(objectMapper.writeValueAsString(order("o1")));

        assertThat(cache.get("o1", loader)).isEqualTo(order("o1"));
        cache.get("o1", loader);

        assertThat(loads).hasValue(0);
        verify(values, times(1)).get(KEY);
        verify(values, never()).set(anyString(), anyString(), any(Duration.class));
    }

    @Test
    @DisplayName("Redis 읽기/쓰기가 실패해도 DB 결과를 반환한다")
    void redisDown() {
        when(values.get(KEY)).thenThrow(new RedisConnectionFailureException("down"));
        doThrow(new RedisConnectionFailureException("down"))
                .when(values).set(anyString(), anyString(), any(Duration.class));

        assertThat(cache.get("o1", loader)).isEqualTo(order("o1"));
        assertThat(loads).hasValue(1);
    }

    @Test
    @DisplayName("깨진 값이나 다른 주문의 값은 무시하고 DB 를 조회한다")
    void corruptedValue() throws Exception {
        when(values.get(KEY)).thenReturn("{broken", "null", objectMapper.writeValueAsString(order("other")));

        for (int i = 0; i < 3; i++) {
            assertThat(cache.get("o1", loader).orderId()).isEqualTo("o1");
            cache.evict("o1");
        }
        assertThat(loads).hasValue(3);
    }

    @Test
    @DisplayName("loader 예외는 그대로 전달하고 cache 하지 않는다")
    void notCachedOnError() {
        Function<String, OrderDetailResponse> failing = id -> {
            loads.incrementAndGet();
            throw new IllegalStateException("not found");
        };

        assertThatThrownBy(() -> cache.get("o1", failing)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> cache.get("o1", failing)).isInstanceOf(IllegalStateException.class);

        assertThat(loads).hasValue(2);
        verify(values, never()).set(anyString(), anyString(), any(Duration.class));
    }

    @Test
    @DisplayName("같은 주문의 동시 miss 는 한 번만 loading 한다")
    void singleFlight() {
        Function<String, OrderDetailResponse> slow = id -> {
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
            return loader.apply(id);
        };

        IntStream.range(0, 20).parallel().forEach(i -> cache.get("o1", slow));

        assertThat(loads).hasValue(1);
    }

    @Test
    @DisplayName("evict 는 Redis 를 먼저 지우고 L1 을 비운다")
    void evict() {
        cache.get("o1", loader);
        // Redis 삭제 시점에 L1 은 아직 남아 있어야 한다
        when(redis.delete(KEY)).thenAnswer(invocation -> {
            cache.get("o1", loader);
            assertThat(loads).hasValue(1);
            return true;
        });

        cache.evict("o1");
        cache.get("o1", loader);

        assertThat(loads).hasValue(2);
        InOrder inOrder = inOrder(redis, values);
        inOrder.verify(redis).delete(KEY);
        inOrder.verify(values).get(KEY);
    }

    @Test
    @DisplayName("Redis 삭제가 실패해도 L1 은 비운다")
    void evictRedisDown() {
        cache.get("o1", loader);
        when(redis.delete(KEY)).thenThrow(new RedisConnectionFailureException("down"));

        cache.evict("o1");
        cache.get("o1", loader);

        assertThat(loads).hasValue(2);
    }
}
