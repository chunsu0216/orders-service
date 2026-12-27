package com.ordersservice.common.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
@JsonFormat(shape = JsonFormat.Shape.OBJECT)
public enum ApiResultCode {
    SUCCESS("0000", "정상 처리되었습니다."),
    INVALID_REQUEST("0400", "잘못된 요청입니다."),
    ORDER_NOT_FOUND("1405", "존재하지 않는 주문입니다."),
    PRODUCT_NOT_FOUND("1404", "존재하지 않는 상품 조합입니다."),
    OUT_OF_STOCK("1402", "재고가 부족합니다."),
    NOT_SALEABLE("1401", "판매 불가 상품입니다."),
    DUPLICATED_ORDER("1409", "이미 처리 중이거나 처리된 주문입니다."),
    ORDER_PROCESS_FAILED("1500", "주문 처리에 실패했습니다."),
    SERVER_ERROR("0500", "서버 에러");

    private final String code;
    private final String message;
}
