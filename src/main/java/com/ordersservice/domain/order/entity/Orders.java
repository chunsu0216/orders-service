package com.ordersservice.domain.order.entity;


import com.ordersservice.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Persistable;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Orders extends BaseEntity implements Persistable<String> {

    @Id
    @Column(name = "id")
    private String id;

    @Column(name = "order_status")
    @Enumerated(EnumType.STRING)
    private OrderStatus orderStatus;

    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @Column(name = "member_name")
    private String memberName;

    @Column(name = "phone_number")
    private String phoneNumber;

    @Column(name = "total_price")
    private Long totalPrice;

    @Column(name = "payment_method")
    private String paymentMethod;

    @Column(name = "zip_code")
    private String zipCode;

    @Column(name = "address")
    private String address;

    @Column(name = "address_detail")
    private String addressDetail;

    @Column(name = "order_date")
    private LocalDateTime orderDate;

    @Builder.Default
    @OneToMany(mappedBy = "orders", cascade = CascadeType.ALL)
    private List<OrderItem> orderItems = new ArrayList<>();

    @Builder.Default
    @OneToMany(mappedBy = "orders", cascade = CascadeType.ALL)
    @OrderBy("createdAt ASC")
    private List<OrderStatusHistory> orderStatusHistories = new ArrayList<>();

    @Override
    @Transient
    public boolean isNew() {
        return getCreatedAt() == null;
    }

    public void addOrderItem(OrderItem orderItem) {
        orderItems.add(orderItem);
        orderItem.setOrders(this);
    }
    public void addOrderStatusHistory(OrderStatusHistory orderStatusHistory) {
        orderStatusHistories.add(orderStatusHistory);
        orderStatusHistory.setOrders(this);
    }

    public void updateDeliveryInfo(String zipCode, String address, String addressDetail){
        this.zipCode = zipCode;
        this.address = address;
        this.addressDetail = addressDetail;
    }

    public void updateOrderStatus(OrderStatus orderStatus){
        this.orderStatus = orderStatus;
    }

    public static Orders create(String id, Long memberId, String memberName, String phoneNumber,
                                 String zipCode, String address, String addressDetail,
                                 String paymentMethod, List<OrderItem> items) {
        long totalPrice = items.stream()
                .mapToLong(item -> item.getPrice() * item.getCount())
                .sum();

        Orders orders = Orders.builder()
                .id(id)
                .orderStatus(OrderStatus.ORDER_PENDING)
                .memberId(memberId)
                .memberName(memberName)
                .phoneNumber(phoneNumber)
                .totalPrice(totalPrice)
                .paymentMethod(paymentMethod)
                .zipCode(zipCode)
                .address(address)
                .addressDetail(addressDetail)
                .orderDate(LocalDateTime.now())
                .build();

        items.forEach(item -> {
            orders.addOrderItem(item);
            OrderItemStatusHistory itemHistory = OrderItemStatusHistory.builder()
                    .oldStatus(null)
                    .newStatus(OrderStatus.ORDER_PENDING)
                    .build();
            item.addOrderItemStatusHistory(itemHistory);
            itemHistory.setOrders(orders);
        });

        OrderStatusHistory orderHistory = OrderStatusHistory.builder()
                .oldStatus(null)
                .newStatus(OrderStatus.ORDER_PENDING)
                .build();
        orders.addOrderStatusHistory(orderHistory);

        return orders;
    }
}
