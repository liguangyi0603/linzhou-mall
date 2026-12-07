package com.linzhou.mall.common.dto;

import lombok.Data;

/** 登录请求 */
@Data
public class LoginRequest {
    private String username;
    private String password;
}