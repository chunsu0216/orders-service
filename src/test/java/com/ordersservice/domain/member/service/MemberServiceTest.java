package com.ordersservice.domain.member.service;

import com.ordersservice.client.common.ExternalApiResponse;
import com.ordersservice.client.member.MemberClient;
import com.ordersservice.client.member.dto.MemberResponse;
import com.ordersservice.common.exception.BusinessException;
import com.ordersservice.common.response.ApiResultCode;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class MemberServiceTest {

    private final MemberClient client = mock(MemberClient.class);
    private final MemberService service = new MemberService(client);
    private final MemberResponse member = new MemberResponse(1L, "홍길동", "010", "1", "서울", "101호");

    @Test
    void returnsMember() {
        when(client.getMember(1L)).thenReturn(
                new ExternalApiResponse<>(new ExternalApiResponse.Result("0000", "ok"), member));
        assertThat(service.getMember(1L)).isEqualTo(member);
    }

    @Test
    void failsOnErrorCodeOrMissingData() {
        when(client.getMember(1L)).thenReturn(
                new ExternalApiResponse<>(new ExternalApiResponse.Result("0500", "x"), member),
                new ExternalApiResponse<>(new ExternalApiResponse.Result("0000", "ok"), null));
        for (int i = 0; i < 2; i++) {
            assertThatThrownBy(() -> service.getMember(1L))
                    .isInstanceOfSatisfying(BusinessException.class,
                            e -> assertThat(e.getResultCode()).isEqualTo(ApiResultCode.ORDER_PROCESS_FAILED));
        }
    }
}
