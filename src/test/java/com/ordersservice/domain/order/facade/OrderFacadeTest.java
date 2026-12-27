package com.ordersservice.domain.order.facade;

import com.ordersservice.client.member.dto.MemberResponse;
import com.ordersservice.client.product.dto.ProductHoldRequest;
import com.ordersservice.client.product.dto.ProductHoldResponse;
import com.ordersservice.common.exception.BusinessException;
import com.ordersservice.common.response.ApiResultCode;
import com.ordersservice.domain.member.service.MemberService;
import com.ordersservice.domain.order.dto.OrderCreateRequest;
import com.ordersservice.domain.order.dto.OrderCreateResponse;
import com.ordersservice.domain.order.service.OrderService;
import com.ordersservice.domain.product.service.ProductService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderFacadeTest {

    @Mock MemberService memberService;
    @Mock ProductService productService;
    @Mock OrderService orderService;
    @InjectMocks OrderFacade orderFacade;

    private final MemberResponse member = new MemberResponse(1L, "홍길동", "01012345678", "12345", "서울", "101호");
    private final List<ProductHoldResponse.Item> held =
            List.of(new ProductHoldResponse.Item(10L, 100L, "상품", 7L, "판매자", 2L, 1000L));

    private static OrderCreateRequest request(OrderCreateRequest.Item... items) {
        return new OrderCreateRequest(List.of(items));
    }

    @Test
    @DisplayName("회원 조회, 재고 예약, 주문 저장 순으로 같은 orderId 를 사용해 처리한다")
    void createOrder() {
        when(memberService.getMember(1L)).thenReturn(member);
        when(productService.validateAndHold(any())).thenReturn(new ProductHoldResponse("ignored", held));

        OrderCreateResponse response = orderFacade.createOrder(1L, request(new OrderCreateRequest.Item(10L, 2L)));

        ArgumentCaptor<ProductHoldRequest> hold = ArgumentCaptor.forClass(ProductHoldRequest.class);
        InOrder order = inOrder(memberService, productService, orderService);
        order.verify(memberService).getMember(1L);
        order.verify(productService).validateAndHold(hold.capture());
        order.verify(orderService).createOrder(response.orderId(), member, held);
        assertThat(hold.getValue().orderId()).isEqualTo(response.orderId()).isNotBlank();
        assertThat(hold.getValue().memberId()).isEqualTo(1L);
    }

    @Test
    @DisplayName("같은 SKU 는 순서를 유지하며 수량을 합산한다")
    void mergesDuplicatedSku() {
        when(memberService.getMember(1L)).thenReturn(member);
        when(productService.validateAndHold(any())).thenReturn(new ProductHoldResponse("ignored", held));

        orderFacade.createOrder(1L, request(new OrderCreateRequest.Item(20L, 1L),
                new OrderCreateRequest.Item(10L, 2L), new OrderCreateRequest.Item(20L, 3L)));

        ArgumentCaptor<ProductHoldRequest> hold = ArgumentCaptor.forClass(ProductHoldRequest.class);
        verify(productService).validateAndHold(hold.capture());
        assertThat(hold.getValue().items()).containsExactly(
                new ProductHoldRequest.Item(20L, 4L), new ProductHoldRequest.Item(10L, 2L));
    }

    @Test
    @DisplayName("합산 수량이 int 범위를 넘으면 재고를 예약하지 않는다")
    void rejectsTooLargeMergedCount() {
        lenient().when(memberService.getMember(1L)).thenReturn(member);

        assertThatThrownBy(() -> orderFacade.createOrder(1L, request(
                new OrderCreateRequest.Item(10L, (long) Integer.MAX_VALUE), new OrderCreateRequest.Item(10L, 1L))))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getResultCode()).isEqualTo(ApiResultCode.INVALID_REQUEST));
        verifyNoInteractions(productService, orderService);
    }

    @Test
    @DisplayName("재고 예약에 실패하면 주문을 저장하지 않는다")
    void doesNotSaveWhenHoldFails() {
        when(memberService.getMember(1L)).thenReturn(member);
        BusinessException failure = new BusinessException(ApiResultCode.OUT_OF_STOCK, "재고 부족");
        when(productService.validateAndHold(any())).thenThrow(failure);

        assertThatThrownBy(() -> orderFacade.createOrder(1L, request(new OrderCreateRequest.Item(10L, 2L))))
                .isSameAs(failure);
        verifyNoInteractions(orderService);
    }

    @Test
    @DisplayName("주문 저장 예외는 그대로 전파한다")
    void propagatesSaveFailure() {
        when(memberService.getMember(1L)).thenReturn(member);
        when(productService.validateAndHold(any())).thenReturn(new ProductHoldResponse("ignored", held));
        RuntimeException failure = new IllegalStateException("db");
        when(orderService.createOrder(anyString(), any(), anyList())).thenThrow(failure);

        assertThatThrownBy(() -> orderFacade.createOrder(1L, request(new OrderCreateRequest.Item(10L, 2L))))
                .isSameAs(failure);
    }
}
