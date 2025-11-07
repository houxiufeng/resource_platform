package com.qunar.marketing.resource.platform.position.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @Author zichengc.li
 * @Date 2024/11/12 13:00
 * @Description
 */
@Getter
@AllArgsConstructor
public enum FreqTypeEnum {

    ORIGINAL_POP(1, "原弹窗"),
    NEW_USER_POP(2, "新客礼包弹窗");

    private final int code;
    private final String desc;

}
