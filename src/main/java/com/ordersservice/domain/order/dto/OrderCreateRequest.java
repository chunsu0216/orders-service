package com.ordersservice.domain.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

public record OrderCreateRequest(@NotEmpty @Valid List<@NotNull Item> items) {
    public record Item(@NotNull @Positive Long skuId,
                       @NotNull @Positive @Max(Integer.MAX_VALUE) Long count) {}
}
