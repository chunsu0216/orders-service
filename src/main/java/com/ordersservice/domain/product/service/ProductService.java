package com.ordersservice.domain.product.service;

import com.ordersservice.client.product.ProductClient;
import com.ordersservice.client.product.dto.ProductHoldRequest;
import com.ordersservice.client.product.dto.ProductHoldResponse;
import com.ordersservice.common.exception.BusinessException;
import com.ordersservice.common.response.ApiResultCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;

import static com.ordersservice.common.response.ApiResultCode.*;

@Service
@RequiredArgsConstructor
public class ProductService {
    private final ProductClient productClient;

    public ProductHoldResponse validateAndHold(ProductHoldRequest request) {
        var response = productClient.validateAndHold(request);
        if (response == null || response.result() == null) {
            throw new BusinessException(ORDER_PROCESS_FAILED, "재고 예약 결과 누락");
        }
        if (!response.isSuccess()) {
            throw new BusinessException(mapError(response.result().code()), "상품 검증 및 재고 예약 실패");
        }

        var data = response.data();
        if (data == null || !matches(request.items(), data.items())) {
            throw new BusinessException(ORDER_PROCESS_FAILED, "재고 예약 상품 정보 오류");
        }
        return data;
    }

    private boolean matches(List<ProductHoldRequest.Item> requested, List<ProductHoldResponse.Item> held) {
        if (held == null || held.size() != requested.size()) {
            return false;
        }
        var remaining = new HashSet<>(requested);
        for (var item : held) {
            if (item == null || item.price() == null
                    || !remaining.remove(new ProductHoldRequest.Item(item.skuId(), item.count()))) {
                return false;
            }
        }
        return remaining.isEmpty();
    }

    private ApiResultCode mapError(String code) {
        return switch (code) {
            case "0404" -> PRODUCT_NOT_FOUND;
            case "0402" -> OUT_OF_STOCK;
            case "0401" -> NOT_SALEABLE;
            case "0400", "0409" -> DUPLICATED_ORDER;
            case null, default -> ORDER_PROCESS_FAILED;
        };
    }
}
