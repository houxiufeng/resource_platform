package com.qunar.marketing.resource.platform.position.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 展示类型枚举
 * @author yunhe.wei
 */
@Getter
@AllArgsConstructor
public enum DisplayTypeEnum {

    FRONT_INTER("frontInter", "前端发券"),

    END_INTER("endInter", "后端发券"),

    STATIC("static", "静态");

    private final String code;

    private final String desc;

    public static DisplayTypeEnum getEnumByCode(String code) {
        for (DisplayTypeEnum typeEnum : DisplayTypeEnum.values()) {
            if (typeEnum.getCode().equals(code)) {
                return typeEnum;
            }
        }
        return null;
    }


}
