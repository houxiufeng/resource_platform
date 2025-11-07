package com.qunar.marketing.resource.platform.position.engine.enums;


import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author yunhe.wei
 */
@Getter
@AllArgsConstructor
public enum OperatorEnum {

    /**
     * 大于等于
     */
    GREATER_THAN("greaterThan", "大于等于"),

    /**
     * 小于
     */
    LESS_THAN("lessThan", "小于"),
    ;

    /**
     * 代码
     */
    private final String code;

    /**
     * 描述
     */
    private final String des;
}
