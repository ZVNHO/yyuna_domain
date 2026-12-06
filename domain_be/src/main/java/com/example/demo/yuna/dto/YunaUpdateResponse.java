package com.example.demo.yuna.dto;

import lombok.Getter;

@Getter
public class YunaUpdateResponse {

    public String message;

    public static YunaUpdateResponse createResponse(String message) {
        YunaUpdateResponse response = new YunaUpdateResponse();
        response.message = message;
        return response;
    }
}
