package com.ordersservice.domain.order.facade;

import com.ordersservice.client.product.dto.ProductHoldRequest;
import com.ordersservice.common.exception.BusinessException;
import com.ordersservice.domain.member.service.MemberService;
import com.ordersservice.domain.order.cache.OrderCache;
import com.ordersservice.domain.order.dto.OrderCreateRequest;
import com.ordersservice.domain.order.dto.OrderCreateResponse;
import com.ordersservice.domain.order.dto.OrderDetailResponse;
import com.ordersservice.domain.order.service.OrderService;
import com.ordersservice.domain.product.service.ProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;

import static com.ordersservice.common.response.ApiResultCode.INVALID_REQUEST;
import static com.ordersservice.common.response.ApiResultCode.ORDER_NOT_FOUND;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderFacade {
    private final MemberService memberService;
    private final ProductService productService;
    private final OrderService orderService;
    private final OrderCache orderCache;

    public OrderDetailResponse getOrder(Long memberId, String orderId) {
        var order = orderCache.get(orderId, orderService::getOrder);
        if (!memberId.equals(order.memberId())) {
            throw new BusinessException(ORDER_NOT_FOUND, ORDER_NOT_FOUND.getMessage());
        }
        return order;
    }

    public OrderCreateResponse createOrder(Long memberId, OrderCreateRequest request) {
        var member = memberService.getMember(memberId);
        String orderId = UUID.randomUUID().toString();
        var holdRequest = new ProductHoldRequest(orderId, memberId, mergeItems(request.items()));
        var held = productService.validateAndHold(holdRequest);

        try {
            orderService.createOrder(orderId, member, held.items());
        } catch (RuntimeException ex) {
            log.error("재고 예약 후 주문 저장 실패 orderId={}", orderId, ex);
            throw ex;
        }
        return new OrderCreateResponse(orderId);
    }

    private List<ProductHoldRequest.Item> mergeItems(List<OrderCreateRequest.Item> items) {
        var counts = new LinkedHashMap<Long, Long>();
        try {
            for (var item : items) {
                long count = counts.merge(item.skuId(), item.count(), Math::addExact);
                Math.toIntExact(count);
            }
        } catch (ArithmeticException ex) {
            throw new BusinessException(INVALID_REQUEST, "상품별 주문 수량 한도 초과");
        }
        return counts.entrySet().stream()
                .map(entry -> new ProductHoldRequest.Item(entry.getKey(), entry.getValue()))
                .toList();
    }
}
