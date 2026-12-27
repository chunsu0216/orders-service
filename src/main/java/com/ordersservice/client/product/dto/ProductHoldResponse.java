package com.ordersservice.client.product.dto;

import java.util.List;

public record ProductHoldResponse(String orderId, List<Item> items) {
    public record Item(Long skuId, Long productId, String productName, Long sellerId,
                       String sellerName, Long count, Long price) {}
}
