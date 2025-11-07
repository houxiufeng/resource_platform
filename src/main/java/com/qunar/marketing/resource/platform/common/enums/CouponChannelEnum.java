package com.qunar.marketing.resource.platform.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 发券位置
 * @author xiaokai.lin
 * @date 2024/3/20 19:12
 */
@Getter
@AllArgsConstructor
public enum CouponChannelEnum {

    LAUNCH_LOGIN_DEFAULT("launchLoginDefault", "启动登录默发"),

    AFTER_PAY_DEFAULT("afterPayDefault", "支付后默发"),

    COUPON("coupon", "活动页券列表"),

    EQUITY("equity", "活动页权益列表");

    private final String code;

    private final String desc;
}
