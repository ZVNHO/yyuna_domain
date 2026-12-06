package com.example.demo.auth.dto;

import lombok.Getter;

@Getter
public class PhoneCodeRequest {
    private String phone;
    private String code; // 인증번호 확인 때만 사용
}
