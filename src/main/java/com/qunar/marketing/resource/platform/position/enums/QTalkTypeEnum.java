package com.qunar.marketing.resource.platform.position.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * qt类型枚举
 * @author xiaokai.lin
 * @date 2024/9/24 19:21
 */
@Getter
@AllArgsConstructor
public enum QTalkTypeEnum {

    GROUP_CHAT("groupchat", "群消息"),

    CHAT("chat", "个人消息");

    private final String code;

    private final String desc;
}
