package com.ordersservice.domain.member.service;

import com.ordersservice.client.member.MemberClient;
import com.ordersservice.client.member.dto.MemberResponse;
import com.ordersservice.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import static com.ordersservice.common.response.ApiResultCode.ORDER_PROCESS_FAILED;

@Service
@RequiredArgsConstructor
public class MemberService {
    private final MemberClient memberClient;

    public MemberResponse getMember(Long memberId) {
        var response = memberClient.getMember(memberId);
        if (response == null || !response.isSuccess() || response.data() == null) {
            throw new BusinessException(ORDER_PROCESS_FAILED, "회원 조회 실패");
        }
        return response.data();
    }
}
