package com.qunar.marketing.resource.platform.common.model;

import lombok.Data;

/**
 * 接口调用返回值
 * @author xiaokai.lin
 * @date 2024/3/12 10:21
 */
@Data
public class InterfaceCallResp {

    /**
     * 状态码
     */
    private Integer code;

    /**
     * 错误消息
     */
    private String message;

    /**
     * 数据，true：校验成功
     */
    private Object data;
}
