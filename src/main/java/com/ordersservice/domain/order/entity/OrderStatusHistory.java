package com.ordersservice.domain.order.entity;

import com.ordersservice.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import static jakarta.persistence.FetchType.LAZY;

@Entity
@Table(name = "order_status_history")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderStatusHistory extends BaseEntity{

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "old_status", length = 50)
    private OrderStatus oldStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_status", length = 50)
    private OrderStatus newStatus;

    @ManyToOne(fetch = LAZY)
    @JoinColumn(name = "order_id", referencedColumnName = "id")
    @Setter
    private Orders orders;

    public void updateOrderStatusHistory(OrderStatus newStatus){
        this.oldStatus = this.newStatus;
        this.newStatus = newStatus;
    }
}
