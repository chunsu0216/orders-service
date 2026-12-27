package com.ordersservice.domain.order.controller;

import com.ordersservice.common.response.ApiResponse;
import com.ordersservice.domain.order.dto.OrderCreateRequest;
import com.ordersservice.domain.order.dto.OrderCreateResponse;
import com.ordersservice.domain.order.dto.OrderDetailResponse;
import com.ordersservice.domain.order.facade.OrderFacade;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class OrderController {
    private final OrderFacade orderFacade;

    @GetMapping("/api/v1/order/{orderId}")
    public ResponseEntity<ApiResponse<OrderDetailResponse>> getOrder(
            @RequestHeader("memberId") Long memberId, @PathVariable("orderId") String orderId) {
        return ResponseEntity.ok(ApiResponse.success(orderFacade.getOrder(memberId, orderId)));
    }

    @PostMapping("/api/v1/order")
    public ResponseEntity<ApiResponse<OrderCreateResponse>> createOrder(
            @RequestHeader("memberId") Long memberId, @Valid @RequestBody OrderCreateRequest request) {
        return ResponseEntity.ok(ApiResponse.success(orderFacade.createOrder(memberId, request)));
    }
}
