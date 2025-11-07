package com.qunar.marketing.resource.platform.position.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 图片类型枚举
 * @author xiaokai.lin
 * @date 2024/6/18 16:31
 */
@Getter
@AllArgsConstructor
public enum ImageTypeEnum {

    STRAIGHT_FRINGE(1, "刘海屏"),

    DYNAMIC_ISLAND(2, "灵动岛");

    private final Integer code;

    private final String desc;
}
