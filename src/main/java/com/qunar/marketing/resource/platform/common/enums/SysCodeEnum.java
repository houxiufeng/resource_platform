package com.qunar.marketing.resource.platform.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 公共会员等级枚举
 * @author xiaokai.lin
 * @date 2023/9/14 17:36
 */
@Getter
@AllArgsConstructor
public enum SysCodeEnum {


    FLIGHT_INNER(2801, "国内机票"),

    FLIGHT_INT(2901, "国际机票");

    private final int code;

    private final String desc;
}
