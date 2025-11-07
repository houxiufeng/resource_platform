package com.qunar.marketing.resource.platform.position.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 状态变更类型枚举
 * @author xiaokai.lin
 * @date 2024/9/5 18:06
 */
@Getter
@AllArgsConstructor
public enum StatusUpdateEnum {

    RESOURCE(1, "资源位变更"),

    ACTIVE(2, "活动变更");

    private final Integer code;

    private final String description;
}
