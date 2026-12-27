package com.ordersservice.domain.order.entity;

import com.ordersservice.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

import static jakarta.persistence.FetchType.LAZY;

@Entity
@Table(name = "order_item")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderItem extends BaseEntity{

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "order_item_status")
    private OrderStatus orderItemStatus;

    @Column(name = "seller_id")
    private Long sellerId;

    @Column(name = "seller_name")
    private String sellerName;

    @Column(name = "product_id")
    private Long productId;

    @Column(name = "product_name")
    private String productName;

    @Column(name = "price")
    private Long price;

    @Column(name = "count")
    private Long count;

    @Column(name = "sku_id")
    private Long skuId;

    @ManyToOne(fetch = LAZY)
    @JoinColumn(name = "order_id", referencedColumnName = "id")
    @Setter
    private Orders orders;

    @Builder.Default
    @OneToMany(mappedBy = "orderItem", cascade = CascadeType.ALL)
    @OrderBy("createdAt ASC")
    private List<OrderItemStatusHistory> orderItemStatusHistories = new ArrayList<>();

    public void addOrderItemStatusHistory(OrderItemStatusHistory history) {
        this.orderItemStatusHistories.add(history);
        history.setOrderItem(this);
    }

    public void updateOrderItemStatus(OrderStatus orderStatus){
        this.orderItemStatus = orderStatus;
    }

    public static OrderItem create(Long skuId, Long productId, String productName,
                                    Long sellerId, String sellerName, Long price, Long count) {
        return OrderItem.builder()
                .orderItemStatus(OrderStatus.ORDER_PENDING)
                .skuId(skuId)
                .productId(productId)
                .productName(productName)
                .sellerId(sellerId)
                .sellerName(sellerName)
                .price(price)
                .count(count)
                .build();
    }
}
