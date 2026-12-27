package com.ordersservice.client.member.dto;

public record MemberResponse(Long id, String name, String phoneNumber, String zipCode,
                             String address, String addressDetail) {}
