package com.ordersservice.domain.order.entity;

import lombok.Getter;

@Getter
public enum OrderStatus {

    ORDER_PENDING("1000", "주문 대기"),
    PAYMENT_SUCCESS("2001", "결제 성공"),
    PAYMENT_FAILED("2002", "결제 실패"),

    SHIPPING_PENDING("3000", "배송 대기"),
    SHIPPING_IN_PROGRESS("3001", "배송 중"),
    SHIPPING_COMPLETED("3002", "배송 완료"),

    PURCHASE_CONFIRMED("4000", "구매 확정"),

    ORDER_CANCELLED("9000", "주문 취소");

    private final String code;
    private final String description;

    OrderStatus(String code, String description) {
        this.code = code;
        this.description = description;
    }
}
