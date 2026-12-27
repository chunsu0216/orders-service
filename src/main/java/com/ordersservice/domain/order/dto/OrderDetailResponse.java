package com.ordersservice.domain.order.dto;

import com.ordersservice.domain.order.entity.OrderItem;
import com.ordersservice.domain.order.entity.OrderStatus;
import com.ordersservice.domain.order.entity.Orders;

import java.time.LocalDateTime;
import java.util.List;

public record OrderDetailResponse(
        String orderId, Long memberId, OrderStatus orderStatus, Long totalPrice, String paymentMethod,
        String memberName, String phoneNumber, String zipCode, String address, String addressDetail,
        LocalDateTime orderDate, List<Item> items) {

    public OrderDetailResponse {
        items = List.copyOf(items);
    }

    public static OrderDetailResponse from(Orders order) {
        return new OrderDetailResponse(order.getId(), order.getMemberId(), order.getOrderStatus(),
                order.getTotalPrice(), order.getPaymentMethod(), order.getMemberName(), order.getPhoneNumber(),
                order.getZipCode(), order.getAddress(), order.getAddressDetail(), order.getOrderDate(),
                order.getOrderItems().stream().map(Item::from).toList());
    }

    public record Item(
            Long orderItemId, Long skuId, Long productId, String productName, Long sellerId,
            String sellerName, Long price, Long count, OrderStatus orderItemStatus) {

        private static Item from(OrderItem item) {
            return new Item(item.getId(), item.getSkuId(), item.getProductId(), item.getProductName(),
                    item.getSellerId(), item.getSellerName(), item.getPrice(), item.getCount(), item.getOrderItemStatus());
        }
    }
}
