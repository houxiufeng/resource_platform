package com.qunar.marketing.resource.platform.position.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 资源位状态枚举
 * @author xiaokai.lin
 * @date 2024/9/4 15:35
 */
@Getter
@AllArgsConstructor
public enum PositionStatusEnum {

    NORMAL(0,  "正常"),

    APPROVING(1, "删除审批中"),

    DELETED(-1,  "删除");

    private final Integer code;

    private final String description;
}
