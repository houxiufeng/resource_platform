package com.qunar.marketing.resource.platform.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 微信券感知查询类型
 * @author xiaokai.lin
 * @date 2025/4/25 11:18
 */
@Getter
@AllArgsConstructor
public enum CouponQueryTypeEnum {

    MARKET_COUPON("marketCoupon", "市场券"),

    COUPON_CENTER("couponCenter", "代金券中心券"),

    COUPON_CENTER_SORT("couponCenterSort", "代金券中心券排序"),

    MARKET_MERGE_BIZ_COUPON("marketMergeBizCoupon", "市场券合并业务线券");

    private final String code;

    private final String desc;

    public static CouponQueryTypeEnum getEnumByCode(String code) {
        return Arrays.stream(CouponQueryTypeEnum.values()).filter(couponQueryTypeEnum ->
                couponQueryTypeEnum.getCode().equals(code)).findFirst().orElse(null);
    }
}
