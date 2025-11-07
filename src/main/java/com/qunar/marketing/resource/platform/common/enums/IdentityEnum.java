package com.qunar.marketing.resource.platform.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 身份枚举
 *
 * @author yunhe.wei
 */
@Getter
@AllArgsConstructor
public enum IdentityEnum {

    /**
     * 新客
     */
    NEW_USER("newUser", "新客"),

    /**
     * 老客
     */
    OLD_USER("oldUser", "老客"),

    /**
     * 流失用户
     */
    LOSER_USER("loserUser", "流失用户"),

    /**
     * 流失风险用户
     */
    LOSER_RISK_USER("loserRiskUser", "流失风险用户"),

    /**
     * 所有用户 包含所有身份
     */
    ORDINARY_USER("ordinaryUser", "所有用户,包含所有身份");

    /**
     * 编号
     */
    private final String code;

    /**
     * 描述
     */
    private final String des;
}
