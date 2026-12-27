package com.ordersservice.common.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@JsonInclude(JsonInclude.Include.NON_NULL)
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class ApiResponse<T> {
    private final ApiResultCode result;
    private final T data;

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(ApiResultCode.SUCCESS, data);
    }

    public static ApiResponse<Void> error(ApiResultCode result) {
        return new ApiResponse<>(result, null);
    }
}
