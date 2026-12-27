package com.ordersservice.domain.order.entity;

import com.ordersservice.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import static jakarta.persistence.FetchType.LAZY;

@Entity
@Table(name = "order_item_status_history")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderItemStatusHistory extends BaseEntity{

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "old_status")
    @Enumerated(EnumType.STRING)
    private OrderStatus oldStatus;

    @Column(name = "new_status")
    @Enumerated(EnumType.STRING)
    private OrderStatus newStatus;

    @ManyToOne(fetch = LAZY)
    @JoinColumn(name = "order_id", referencedColumnName = "id")
    @Setter
    private Orders orders;

    @ManyToOne(fetch = LAZY)
    @JoinColumn(name = "order_item_id", referencedColumnName = "id")
    private OrderItem orderItem;

    public void setOrderItem(OrderItem orderItem) {
        this.orderItem = orderItem;
        // 연관관계 역방향 동기화
        if (orderItem != null && !orderItem.getOrderItemStatusHistories().contains(this)) {
            orderItem.getOrderItemStatusHistories().add(this);
        }
    }

    public void updateOrderItemStatusHistory(OrderStatus newStatus){
        this.oldStatus = this.newStatus;
        this.newStatus = newStatus;
    }


}
