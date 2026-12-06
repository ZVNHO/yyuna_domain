package com.example.demo.auth.dto;

import lombok.Getter;

@Getter
public class PasswordResetRequest {
    private String username;
    private String email;
}
