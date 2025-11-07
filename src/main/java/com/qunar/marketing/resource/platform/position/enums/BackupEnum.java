package com.qunar.marketing.resource.platform.position.enums;

import com.qunar.flight.qmonitor.QMonitor;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 是否需要兜底枚举
 * @author xiaokai.lin
 * @date 2023/11/22 14:26
 */
@Getter
@AllArgsConstructor
public enum BackupEnum {

    NOT_BACKUP("0", "不需要兜底"),

    NEED_BACKUP("1", "需要兜底");

    private final String code;

    private final String desc;

    public static BackupEnum getEnumByCode(String code) {
        for (BackupEnum typeEnum : BackupEnum.values()) {
            if (typeEnum.getCode().equals(code)) {
                return typeEnum;
            }
        }
        QMonitor.recordOne("get_backup_enum_error");
        return null;
    }
}


