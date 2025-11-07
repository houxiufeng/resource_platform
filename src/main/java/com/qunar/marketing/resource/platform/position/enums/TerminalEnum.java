package com.qunar.marketing.resource.platform.position.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 端枚举
 *
 * @author yunhe.wei
 */
@Getter
@AllArgsConstructor
public enum TerminalEnum {

    /**
     * APP
     */
    APP("app", "APP"),

    /**
     * H5
     */
    H5("h5", "H5"),

    /**
     * 小程序
     */
    APPLET("applet", "applet"),

    /**
     * 未知
     */
    UN_KNOWN("unKnown", "未知");

    /**
     * 编号
     */
    private final String code;

    /**
     * 描述
     */
    private final String des;

    /**
     * 通过编号获取枚举
     * @param code 编号
     * @return     枚举
     */
    public static TerminalEnum getEnumByCode(String code) {
        return Arrays.stream(TerminalEnum.values()).filter(s ->
                s.getCode().equals(code)).findFirst().orElse(null);
    }
}
