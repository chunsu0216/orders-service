package com.ordersservice.client.product.dto;

import java.util.List;

public record ProductHoldRequest(String orderId, Long memberId, List<Item> items) {
    public record Item(Long skuId, Long count) {}
}
