package com.ordersservice.domain.order;

import com.ordersservice.domain.order.entity.OrderStatus;
import com.ordersservice.domain.order.entity.Orders;
import com.ordersservice.domain.order.repository.OrderRepository;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** 외부 서비스는 로컬 HTTP stub, DB 는 H2 로 대체해 HTTP 요청부터 저장까지 검증한다. */
@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:order-create;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class OrderCreateIntegrationTest {

    private static final HttpServer STUB = startStub();
    private static volatile String productBody;
    private static volatile int productStatus;
    private static volatile String receivedMemberId;

    @Autowired MockMvc mockMvc;
    @Autowired OrderRepository orderRepository;
    @Autowired TransactionTemplate transactionTemplate;

    @DynamicPropertySource
    static void clientUrls(DynamicPropertyRegistry registry) {
        String url = "http://localhost:" + STUB.getAddress().getPort();
        registry.add("spring.cloud.openfeign.client.config.commerce-member.url", () -> url);
        registry.add("spring.cloud.openfeign.client.config.commerce-product.url", () -> url);
    }

    @AfterAll
    static void stopStub() {
        STUB.stop(0);
    }

    @BeforeEach
    void setUp() {
        orderRepository.deleteAll();
        productStatus = 200;
        productBody = """
                {"result":{"code":"0000","message":"ok"},"data":{"orderId":"x","items":[
                {"skuId":10,"productId":100,"productName":"상품A","sellerId":7,"sellerName":"판매자","count":2,"price":1000},
                {"skuId":20,"productId":200,"productName":"상품B","sellerId":8,"sellerName":"판매자2","count":1,"price":500}]}}""";
    }

    @Test
    @DisplayName("주문, 상품, 상태 이력을 함께 저장한다")
    void createsOrder() throws Exception {
        requestOrder().andExpect(status().isOk()).andExpect(jsonPath("$.result.code").value("0000"));

        assertThat(receivedMemberId).isEqualTo("1");
        transactionTemplate.executeWithoutResult(tx -> {
            assertThat(orderRepository.findAll()).singleElement().satisfies(order -> {
                assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.ORDER_PENDING);
                assertThat(order.getTotalPrice()).isEqualTo(2500L);
                assertThat(order.getMemberName()).isEqualTo("홍길동");
                assertThat(order.getAddress()).isEqualTo("서울");
                assertThat(order.isNew()).isFalse();
                assertThat(order.getOrderStatusHistories()).singleElement()
                        .satisfies(h -> assertThat(h.getNewStatus()).isEqualTo(OrderStatus.ORDER_PENDING));
                assertThat(order.getOrderItems()).hasSize(2).allSatisfy(item ->
                        assertThat(item.getOrderItemStatusHistories()).singleElement().satisfies(h -> {
                            assertThat(h.getOrders()).isSameAs(order);
                            assertThat(h.getNewStatus()).isEqualTo(OrderStatus.ORDER_PENDING);
                        }));
            });
        });
        assertThat(new Orders().isNew()).isTrue();
    }

    @Test
    @DisplayName("재고가 부족하면 주문을 저장하지 않는다")
    void outOfStock() throws Exception {
        productBody = "{\"result\":{\"code\":\"0402\",\"message\":\"재고 부족입니다.\"}}";
        requestOrder().andExpect(status().isOk()).andExpect(jsonPath("$.result.code").value("1402"));
        assertThat(orderRepository.count()).isZero();
    }

    @Test
    @DisplayName("상품 서비스 장애 시 502 를 반환하고 주문을 저장하지 않는다")
    void productServerError() throws Exception {
        productStatus = 500;
        requestOrder().andExpect(status().isBadGateway());
        assertThat(orderRepository.count()).isZero();
    }

    private org.springframework.test.web.servlet.ResultActions requestOrder() throws Exception {
        return mockMvc.perform(post("/api/v1/order").header("memberId", 1).contentType(MediaType.APPLICATION_JSON)
                .content("{\"items\":[{\"skuId\":10,\"count\":2},{\"skuId\":20,\"count\":1}]}"));
    }

    private static HttpServer startStub() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
            server.createContext("/api/v1/member", exchange -> {
                receivedMemberId = exchange.getRequestHeaders().getFirst("memberId");
                respond(exchange, 200, """
                        {"result":{"code":"0000","message":"ok"},"data":{"id":1,"name":"홍길동",
                        "phoneNumber":"01012345678","zipCode":"12345","address":"서울","addressDetail":"101호"}}""");
            });
            server.createContext("/api/v1/products/validate-and-hold",
                    exchange -> respond(exchange, productStatus, productBody));
            server.start();
            return server;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void respond(com.sun.net.httpserver.HttpExchange exchange, int status, String body)
            throws IOException {
        try (exchange) {
            exchange.getRequestBody().readAllBytes();
            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
        }
    }
}
