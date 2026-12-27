package com.ordersservice.domain.product.service;

import com.ordersservice.client.common.ExternalApiResponse;
import com.ordersservice.client.product.ProductClient;
import com.ordersservice.client.product.dto.ProductHoldRequest;
import com.ordersservice.client.product.dto.ProductHoldResponse;
import com.ordersservice.common.exception.BusinessException;
import com.ordersservice.common.response.ApiResultCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProductServiceTest {

    private static final ExternalApiResponse.Result OK = new ExternalApiResponse.Result("0000", "ok");
    private final ProductClient client = mock(ProductClient.class);
    private final ProductService service = new ProductService(client);
    private final ProductHoldRequest request =
            new ProductHoldRequest("order", 1L, List.of(new ProductHoldRequest.Item(10L, 2L)));

    private static ProductHoldResponse.Item item(Long skuId, Long count, Long price) {
        return new ProductHoldResponse.Item(skuId, 100L, "상품", 7L, "판매자", count, price);
    }

    private void assertFails(ApiResultCode expected) {
        assertThatThrownBy(() -> service.validateAndHold(request))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getResultCode()).isEqualTo(expected));
    }

    @Test
    @DisplayName("성공 응답을 반환한다")
    void success() {
        ProductHoldResponse data = new ProductHoldResponse("order", List.of(item(10L, 2L, 1000L)));
        when(client.validateAndHold(request)).thenReturn(new ExternalApiResponse<>(OK, data));
        assertThat(service.validateAndHold(request)).isEqualTo(data);
    }

    @ParameterizedTest
    @CsvSource({"0404,PRODUCT_NOT_FOUND", "0402,OUT_OF_STOCK", "0401,NOT_SALEABLE",
            "0400,DUPLICATED_ORDER", "0409,DUPLICATED_ORDER", "0500,ORDER_PROCESS_FAILED", ",ORDER_PROCESS_FAILED"})
    @DisplayName("상품 서비스 결과 코드를 변환한다")
    void mapsErrorCode(String code, ApiResultCode expected) {
        when(client.validateAndHold(request))
                .thenReturn(new ExternalApiResponse<>(new ExternalApiResponse.Result(code, "x"), null));
        assertFails(expected);
    }

    static Stream<ExternalApiResponse<ProductHoldResponse>> malformed() {
        return Stream.of(
                new ExternalApiResponse<>(null, null),
                new ExternalApiResponse<>(OK, null),
                new ExternalApiResponse<>(OK, new ProductHoldResponse("order", null)),
                new ExternalApiResponse<>(OK, new ProductHoldResponse("order", List.of())),
                new ExternalApiResponse<>(OK, new ProductHoldResponse("order", List.of(item(11L, 2L, 1000L)))),
                new ExternalApiResponse<>(OK, new ProductHoldResponse("order", List.of(item(10L, 1L, 1000L)))),
                new ExternalApiResponse<>(OK, new ProductHoldResponse("order",
                        List.of(item(10L, 2L, 1000L), item(10L, 2L, 1000L)))),
                new ExternalApiResponse<>(OK, new ProductHoldResponse("order", List.of(item(10L, 2L, null)))));
    }

    @ParameterizedTest
    @MethodSource("malformed")
    @DisplayName("요청과 맞지 않는 응답은 주문 처리 실패로 본다")
    void rejectsMalformed(ExternalApiResponse<ProductHoldResponse> response) {
        when(client.validateAndHold(request)).thenReturn(response);
        assertFails(ApiResultCode.ORDER_PROCESS_FAILED);
    }
}
