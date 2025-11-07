package com.qunar.marketing.resource.platform.position.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 排序类型枚举
 */
@Getter
@AllArgsConstructor
public enum SortTypeEnum {

    /**
     * 意向业务线排序
     */
    INTENTION_SORT("intentionSort", "意向业务线排序"),
    /**
     * 业务排序，前端参数传过来
     */
    BIZ_SORT("bizLineSort", "业务排序"),

    /**
     * 顺序循环排序
     */
    LOOP_SORT("loopSort", "顺序循环排序");

    /**
     * 编号
     */
    private final String code;

    /**
     * 描述
     */
    private final String des;

    public static SortTypeEnum getEnumByCode(String code) {
        for (SortTypeEnum bdSourceEnum : SortTypeEnum.values()) {
            if (bdSourceEnum.getCode().equals(code)) {
                return bdSourceEnum;
            }
        }
        return null;
    }


}
