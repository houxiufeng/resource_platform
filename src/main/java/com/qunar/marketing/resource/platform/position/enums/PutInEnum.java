package com.qunar.marketing.resource.platform.position.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 投放类型枚举
 *
 * @author yunhe.wei
 */
@Getter
@AllArgsConstructor
public enum PutInEnum {

    COMMON(0, "通用的投放", "commonService"),

    AUTO(1, "自动化投放", "autoService"),

    RESOURCE(2, "资源位审核", "resourceService");

    private final Integer code;

    private final String desc;

    private final String serviceName;

    public static PutInEnum getEnumByCode(Integer code) {
        if (code == null) {
            return PutInEnum.COMMON;
        }
        for (PutInEnum putInEnum : PutInEnum.values()) {
            if (putInEnum.getCode().equals(code)) {
                return putInEnum;
            }
        }
        return PutInEnum.COMMON;
    }
}


