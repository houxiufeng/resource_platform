package com.qunar.marketing.resource.platform.position.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @Author huihui.yan
 * @Date 2024/11/6
 * @Description
 */
@Getter
@AllArgsConstructor
public enum ActivitySortEnum {
    ASC(1, "升序"),
    DESC(0, "降序");

    private final int code;

    private final String desc;

    public static ActivitySortEnum getByCode(int code) {
        for (ActivitySortEnum value : values()) {
            if (value.code == code) {
                return value;
            }
        }
        return null;
    }

}
