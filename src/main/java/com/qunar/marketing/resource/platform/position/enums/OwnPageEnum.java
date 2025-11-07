package com.qunar.marketing.resource.platform.position.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 所属页面枚举
 * @author yunhe.wei
 */
@Getter
@AllArgsConstructor
public enum OwnPageEnum {

    /**
     * 代金券中心
     */
    COUPON_CENTER("couponCenter", "代金券中心"),

    /**
     * 火车list页
     */
    TRAIN_LIST("trainList", "火车list页"),

    /**
     * 火车ota页
     */
    TRAIN_OTA("trainOta", "火车ota页"),

    /**
     * 大首页
     */
    APP_HOME("appHome", "大首页"),

    /**
     * 订单中心
     */
    ORDER_CENTER("orderCenter", "订单中心"),

    /**
     * 未知
     */
    UN_KNOWN("unKnown", "未知");

    /**
     * 编号
     */
    private final String code;

    /**
     * 描述
     */
    private final String des;
}
