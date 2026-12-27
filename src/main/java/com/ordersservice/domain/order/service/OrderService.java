package com.ordersservice.domain.order.service;

import com.ordersservice.client.member.dto.MemberResponse;
import com.ordersservice.client.product.dto.ProductHoldResponse;
import com.ordersservice.common.exception.BusinessException;
import com.ordersservice.domain.order.dto.OrderDetailResponse;
import com.ordersservice.domain.order.entity.OrderItem;
import com.ordersservice.domain.order.entity.Orders;
import com.ordersservice.domain.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.ordersservice.common.response.ApiResultCode.ORDER_NOT_FOUND;

@Service
@RequiredArgsConstructor
public class OrderService {
    private final OrderRepository orderRepository;

    @Transactional(readOnly = true)
    public OrderDetailResponse getOrder(String orderId) {
        var order = orderRepository.findWithItemsById(orderId)
                .orElseThrow(() -> new BusinessException(ORDER_NOT_FOUND, ORDER_NOT_FOUND.getMessage()));
        return OrderDetailResponse.from(order);
    }

    @Transactional
    public Orders createOrder(String orderId, MemberResponse member, List<ProductHoldResponse.Item> items) {
        var orderItems = items.stream()
                .map(item -> OrderItem.create(item.skuId(), item.productId(), item.productName(),
                        item.sellerId(), item.sellerName(), item.price(), item.count()))
                .toList();
        Orders order = Orders.create(orderId, member.id(), member.name(), member.phoneNumber(),
                member.zipCode(), member.address(), member.addressDetail(), null, orderItems);
        return orderRepository.save(order);
    }
}
