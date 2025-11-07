package com.qunar.marketing.resource.platform.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 发券端
 * @author xiaokai.lin
 * @date 2024/3/21 14:06
 */
@Getter
@AllArgsConstructor
public enum CouponTerminalEnum {

    APP("app", "app"),

    WECHAT("wechat$$$small", "微信小程序"),

    UN_KNOW("un_know", "未知");

    private final String code;

    private final String desc;
}
