package com.qunar.marketing.resource.platform.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ApolloTaskStatusEnum {


    PROCESSING("PROCESSING", "处理中"),

    COMPLETED("COMPLETED", "完成");

    private final String code;

    private final String desc;
}
