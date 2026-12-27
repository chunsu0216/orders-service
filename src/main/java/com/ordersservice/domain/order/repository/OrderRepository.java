package com.ordersservice.domain.order.repository;

import com.ordersservice.domain.order.entity.Orders;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<Orders, String> {}
