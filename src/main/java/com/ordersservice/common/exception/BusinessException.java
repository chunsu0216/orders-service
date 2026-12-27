package com.ordersservice.common.exception;

import com.ordersservice.common.response.ApiResultCode;
import lombok.Getter;

@Getter
public class BusinessException extends RuntimeException {
    private final ApiResultCode resultCode;

    public BusinessException(ApiResultCode resultCode, String message) {
        super(message);
        this.resultCode = resultCode;
    }
}
