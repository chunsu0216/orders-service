package com.ordersservice.domain.order.repository;

import com.ordersservice.domain.order.entity.Orders;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface OrderRepository extends JpaRepository<Orders, String> {
    @Query("select o from Orders o left join fetch o.orderItems where o.id = :orderId")
    Optional<Orders> findWithItemsById(@Param("orderId") String orderId);
}
