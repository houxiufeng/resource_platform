package com.qunar.marketing.resource.platform.position.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 资源位类型枚举
 *
 * @author yunhe.wei
 */
@Getter
@AllArgsConstructor
public enum ResourceTypeEnum {

    FOUR_GRAPH_ONE_TEXT("fourGraphOneText", "四图一文"),

    APPLET_COUPON_BANNER("appletCouponBanner", "小程序券banner"),

    LOGIN_POP("loginPop", "登录弹窗"),

    CUSTOM_FIELD("customField", "自定义字段");

    private final String code;

    private final String desc;

    public static ResourceTypeEnum getEnumByCode(String code) {
        for (ResourceTypeEnum typeEnum : ResourceTypeEnum.values()) {
            if (typeEnum.getCode().equals(code)) {
                return typeEnum;
            }
        }
        return CUSTOM_FIELD;
    }
}
