package com.ordersservice.domain.order.controller;

import com.ordersservice.common.exception.BusinessException;
import com.ordersservice.common.response.ApiResultCode;
import com.ordersservice.domain.order.dto.OrderCreateResponse;
import com.ordersservice.domain.order.facade.OrderFacade;
import feign.FeignException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(OrderController.class)
class OrderControllerTest {

    private static final String VALID = "{\"items\":[{\"skuId\":10,\"count\":2}]}";

    @Autowired MockMvc mockMvc;
    @MockitoBean OrderFacade orderFacade;

    private MockHttpServletRequestBuilder order(String body) {
        return post("/api/v1/order").contentType(MediaType.APPLICATION_JSON).content(body);
    }

    @Test
    @DisplayName("주문을 생성하고 orderId 를 반환한다")
    void success() throws Exception {
        when(orderFacade.createOrder(eq(1L), any())).thenReturn(new OrderCreateResponse("order-1"));
        mockMvc.perform(order(VALID).header("memberId", 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.code").value("0000"))
                .andExpect(jsonPath("$.data.orderId").value("order-1"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"items\":[]}", "{\"items\":[null]}", "{\"items\":[{\"count\":1}]}",
            "{\"items\":[{\"skuId\":10}]}", "{\"items\":[{\"skuId\":10,\"count\":0}]}",
            "{\"items\":[{\"skuId\":0,\"count\":1}]}", "{\"items\":[{\"skuId\":10,\"count\":2147483648}]}", "{broken"})
    @DisplayName("잘못된 요청 본문은 400 을 반환한다")
    void invalidBody(String body) throws Exception {
        mockMvc.perform(order(body).header("memberId", 1))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.result.code").value("0400"));
        verifyNoInteractions(orderFacade);
    }

    @Test
    @DisplayName("memberId 헤더가 없거나 숫자가 아니면 400 을 반환한다")
    void invalidHeader() throws Exception {
        mockMvc.perform(order(VALID)).andExpect(status().isBadRequest());
        mockMvc.perform(order(VALID).header("memberId", "abc")).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("업무 예외는 200 과 결과 코드로 반환한다")
    void businessException() throws Exception {
        when(orderFacade.createOrder(any(), any()))
                .thenThrow(new BusinessException(ApiResultCode.OUT_OF_STOCK, "내부 메시지"));
        mockMvc.perform(order(VALID).header("memberId", 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.code").value("1402"))
                .andExpect(jsonPath("$.result.message").value("재고가 부족합니다."));
    }

    @Test
    @DisplayName("외부 서비스 장애는 502, 알 수 없는 예외는 500 을 반환한다")
    void serverErrors() throws Exception {
        when(orderFacade.createOrder(any(), any()))
                .thenThrow(mock(FeignException.class)).thenThrow(new IllegalStateException("secret"));
        mockMvc.perform(order(VALID).header("memberId", 1)).andExpect(status().isBadGateway());
        mockMvc.perform(order(VALID).header("memberId", 1)).andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.result.message").value("서버 에러"));
    }

    @Test
    @DisplayName("주문 조회는 memberId 와 orderId 를 전달하며 memberId 헤더가 필수다")
    void getOrder() throws Exception {
        mockMvc.perform(get("/api/v1/order/order-1").header("memberId", 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.code").value("0000"));
        verify(orderFacade).getOrder(1L, "order-1");

        mockMvc.perform(get("/api/v1/order/order-1")).andExpect(status().isBadRequest());
        verifyNoMoreInteractions(orderFacade);
    }

    @Test
    @DisplayName("Spring MVC 표준 오류의 상태 코드를 유지한다")
    void keepsMvcStatus() throws Exception {
        mockMvc.perform(get("/api/v1/order")).andExpect(status().isMethodNotAllowed());
        mockMvc.perform(get("/unknown")).andExpect(status().isNotFound());
        mockMvc.perform(post("/api/v1/order").header("memberId", 1).contentType(MediaType.TEXT_PLAIN).content("x"))
                .andExpect(status().isUnsupportedMediaType());
    }
}
