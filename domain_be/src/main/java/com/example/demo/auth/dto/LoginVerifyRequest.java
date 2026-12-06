package com.example.demo.auth.dto;

import lombok.Getter;

@Getter
public class LoginVerifyRequest {
    private String challenge;
    private String code;
}
