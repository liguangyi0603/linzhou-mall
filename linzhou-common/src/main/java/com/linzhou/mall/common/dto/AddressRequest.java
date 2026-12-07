package com.linzhou.mall.common.dto;

import lombok.Data;

/** 地址新增/修改请求 */
@Data
public class AddressRequest {
    private String receiver;
    private String phone;
    private String province;
    private String city;
    private String district;
    private String detail;
    private Integer isDefault;
}