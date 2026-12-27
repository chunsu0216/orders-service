package com.ordersservice.domain.order;

import com.ordersservice.domain.order.cache.OrderCache;
import com.ordersservice.domain.order.entity.OrderItem;
import com.ordersservice.domain.order.entity.Orders;
import com.ordersservice.domain.order.repository.OrderRepository;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** DB 는 H2, Redis 는 로컬 Redis(localhost:6379) 를 사용해 조회 흐름 전체를 검증한다. */
@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:order-get;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.generate_statistics=true"
})
@AutoConfigureMockMvc
class OrderGetIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired OrderRepository orderRepository;
    @Autowired OrderCache orderCache;
    @Autowired StringRedisTemplate redis;
    @Autowired EntityManagerFactory entityManagerFactory;

    @Test
    @DisplayName("최초 조회만 쿼리 1건으로 DB 를 읽고, cache hit 에도 소유자를 검증한다")
    void getsOrderThroughCaches() throws Exception {
        String orderId = UUID.randomUUID().toString();
        String key = "orders:order:v1:" + orderId;
        orderRepository.save(Orders.create(orderId, 1L, "홍길동", "010", "12345", "서울", "101호", null, List.of(
                OrderItem.create(10L, 100L, "상품A", 7L, "판매자", 1000L, 2L),
                OrderItem.create(20L, 200L, "상품B", 8L, "판매자2", 500L, 1L))));
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();

        try {
            expectOrder(request(1L, orderId), orderId);
            assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
            assertThat(redis.getExpire(key)).isBetween(1L, 600L);

            expectOrder(request(1L, orderId), orderId);
            request(2L, orderId).andExpect(jsonPath("$.result.code").value("1405"))
                    .andExpect(jsonPath("$.data").doesNotExist());
            assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);

            // L1 만 비워지고 Redis 에 남은 상태: evict 대신 DB 행을 지워 Redis hit 를 확인한다
            String json = redis.opsForValue().get(key);
            orderCache.evict(orderId);
            redis.opsForValue().set(key, json);
            orderRepository.deleteById(orderId);
            statistics.clear();
            expectOrder(request(1L, orderId), orderId);
            assertThat(statistics.getPrepareStatementCount()).isZero();
        } finally {
            redis.delete(key);
        }
    }

    @Test
    @DisplayName("없는 주문은 1405 를 반환하고 cache 하지 않는다")
    void notFound() throws Exception {
        String orderId = UUID.randomUUID().toString();

        request(1L, orderId).andExpect(status().isOk()).andExpect(jsonPath("$.result.code").value("1405"));

        assertThat(redis.hasKey("orders:order:v1:" + orderId)).isFalse();
    }

    private ResultActions request(Long memberId, String orderId) throws Exception {
        return mockMvc.perform(get("/api/v1/order/{orderId}", orderId).header("memberId", memberId));
    }

    private void expectOrder(ResultActions actions, String orderId) throws Exception {
        actions.andExpect(status().isOk())
                .andExpect(jsonPath("$.result.code").value("0000"))
                .andExpect(jsonPath("$.data.orderId").value(orderId))
                .andExpect(jsonPath("$.data.totalPrice").value(2500))
                .andExpect(jsonPath("$.data.orderStatus").value("ORDER_PENDING"))
                .andExpect(jsonPath("$.data.orderDate").isString())
                .andExpect(jsonPath("$.data.items.length()").value(2));
    }
}
