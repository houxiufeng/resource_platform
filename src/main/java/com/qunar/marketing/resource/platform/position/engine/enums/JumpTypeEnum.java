package com.qunar.marketing.resource.platform.position.engine.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

@Getter
@AllArgsConstructor
public enum JumpTypeEnum {
    /**
     * 跳转URL
     */
    URL("url", "跳转URL"),

    /**
     * 半浮层
     */
    SEMI_FLOATING("semi_floating", "半浮层"),
    /**
     * 隐藏
     */
    HIDE("hide", "隐藏"),
    ;



    /**
     * 代码
     */
    private final String code;

    /**
     * 描述
     */
    private final String desc;

    public static JumpTypeEnum getEnumByCode(String code) {
        return Arrays.stream(JumpTypeEnum.values()).filter(jumpTypeEnum -> jumpTypeEnum.getCode().equals(code)).findFirst().orElse(null);
    }
}
