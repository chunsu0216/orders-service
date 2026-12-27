package com.ordersservice.client.common;

public record ExternalApiResponse<T>(Result result, T data) {
    public record Result(String code, String message) {}

    public boolean isSuccess() {
        return result != null && "0000".equals(result.code());
    }
}
