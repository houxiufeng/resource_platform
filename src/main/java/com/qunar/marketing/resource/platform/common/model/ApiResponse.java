package com.qunar.marketing.resource.platform.common.model;

import lombok.Data;

@Data
public class ApiResponse<T> {
    private Integer code;
    private String msg;
    private T data;

}
