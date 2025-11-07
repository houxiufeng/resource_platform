package com.qunar.marketing.resource.platform.position.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Getter
@AllArgsConstructor
public enum ActivityEventEnum {

    ONLINE("online", "上线", "commonNoticeService", true, true),

    OFFLINE("offline", "下线", "commonNoticeService", true, true),

    ROLLBACK("rollback", "回滚", "commonNoticeService", true, true),

    ACTIVITY_EXPIRE("activityExpire", "活动到期", "activityExpireNoticeService", true, false),

    STRATEGY_EXPIRE("strategyExpire", "策略到期", "strategyExpireNoticeService", true, false);

    private final String code;

    private final String desc;

    private final String service;

    private final boolean qTalk;

    private final boolean noc;

    public static ActivityEventEnum getEnumByCode(String code) {
        for (ActivityEventEnum typeEnum : ActivityEventEnum.values()) {
            if (typeEnum.getCode().equals(code)) {
                return typeEnum;
            }
        }
        return null;
    }
}
