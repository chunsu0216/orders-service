package com.ordersservice.client.member;

import com.ordersservice.client.common.ExternalApiResponse;
import com.ordersservice.client.member.dto.MemberResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "commerce-member")
public interface MemberClient {
    @GetMapping("/api/v1/member")
    ExternalApiResponse<MemberResponse> getMember(@RequestHeader("memberId") Long memberId);
}
