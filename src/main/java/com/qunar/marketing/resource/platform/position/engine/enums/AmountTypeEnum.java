package com.qunar.marketing.resource.platform.position.engine.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 金额类型
 * @author xiaokai.lin
 * @date 2024/4/19 14:12
 */
@Getter
@AllArgsConstructor
public enum AmountTypeEnum {

    AMOUNT(0, "金额类"),

    DISCOUNT(1, "折扣类"),

    EQUITY(9, "权益类")
    ;

    private final Integer code;

    private final String desc;
}
