package com.ordersservice.common.exception;

import com.ordersservice.common.response.ApiResponse;
import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import static com.ordersservice.common.response.ApiResultCode.INVALID_REQUEST;
import static com.ordersservice.common.response.ApiResultCode.SERVER_ERROR;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusiness(BusinessException ex) {
        log.warn("주문 처리 오류 [{}] {}", ex.getResultCode(), ex.getMessage());
        return ResponseEntity.ok(ApiResponse.error(ex.getResultCode()));
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class,
            MissingRequestHeaderException.class, MethodArgumentTypeMismatchException.class,
            HandlerMethodValidationException.class})
    public ResponseEntity<ApiResponse<Void>> handleInvalidRequest() {
        return ResponseEntity.badRequest().body(ApiResponse.error(INVALID_REQUEST));
    }

    @ExceptionHandler(FeignException.class)
    public ResponseEntity<ApiResponse<Void>> handleFeign(FeignException ex) {
        log.error("외부 서비스 호출 실패", ex);
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(ApiResponse.error(SERVER_ERROR));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleException(Exception ex) {
        if (ex instanceof ErrorResponse error) {
            var status = error.getStatusCode();
            return ResponseEntity.status(status).headers(error.getHeaders())
                    .body(ApiResponse.error(status.is4xxClientError() ? INVALID_REQUEST : SERVER_ERROR));
        }
        log.error("서버 오류", ex);
        return ResponseEntity.internalServerError().body(ApiResponse.error(SERVER_ERROR));
    }
}
