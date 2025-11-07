package com.qunar.marketing.resource.platform.position.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * app首页弹窗类型枚举
 * @author xiaokai.lin
 * @date 2024/11/15 15:18
 */
@Getter
@AllArgsConstructor
public enum AppHomePagePopupTypeEnum {

    SINGLE_IMAGE_LOTTIE(1, "单图单Lottie"),

    HY_PAGE(2, "HY页面"),

    FULL_SCREEN(4, "全屏")
    ;

    private final Integer code;

    private final String desc;
}
