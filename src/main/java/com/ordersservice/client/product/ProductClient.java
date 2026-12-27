package com.ordersservice.client.product;

import com.ordersservice.client.common.ExternalApiResponse;
import com.ordersservice.client.product.dto.ProductHoldRequest;
import com.ordersservice.client.product.dto.ProductHoldResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "commerce-product")
public interface ProductClient {
    @PostMapping("/api/v1/products/validate-and-hold")
    ExternalApiResponse<ProductHoldResponse> validateAndHold(@RequestBody ProductHoldRequest request);
}
