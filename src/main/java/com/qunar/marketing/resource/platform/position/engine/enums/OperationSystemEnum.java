package com.qunar.marketing.resource.platform.position.engine.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author xiaokai.lin
 * @date 2024/2/19 14:49
 *
 * 鸿蒙vid适配：https://wiki.corp.qunar.com/pages/viewpage.action?pageId=1027259997
 */
@Getter
@AllArgsConstructor
public enum OperationSystemEnum {

    ADR("adr", "60", "adr"),

    HARMONY("harmony", "50", "harmony"),

    IOS("ios", "80", "ios"),

    WX("wx", "00", "wx");

    private final String code;

    private final String vid;

    private final String des;
}
