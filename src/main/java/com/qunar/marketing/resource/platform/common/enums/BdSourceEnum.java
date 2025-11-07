package com.qunar.marketing.resource.platform.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 来源
 *
 * @author yunhe.wei
 */
@Getter
@AllArgsConstructor
public enum BdSourceEnum {

    /**
     * APP首页四大金刚资源位
     */
    APP_FOUR_RESOURCE("appFourResource", "APP"),

    /**
     * APP我的优惠券
     */
    APP_MY_COUPONS("appMyCoupons", "APP"),
    ;

    /**
     * 编号
     */
    private final String code;

    /**
     * 描述
     */
    private final String des;

}
