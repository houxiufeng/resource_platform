package com.qunar.marketing.resource.platform.position.enums;

import com.qunar.flight.qmonitor.QMonitor;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 是否为资源组枚举
 *
 * @author xiaokai.lin
 * @date 2023/11/22 14:23
 */
@Getter
@AllArgsConstructor
public enum PositionTypeEnum {

    COMMON("0", "COMMON", "普通资源位"),

    GROUP("1", "GROUP", "资源组");

    private final String code;

    private final String engCode;

    private final String cnDesc;

    public static PositionTypeEnum getEnumByCode(String code) {
        for (PositionTypeEnum positionTypeEnum : PositionTypeEnum.values()) {
            if (positionTypeEnum.getCode().equals(code)) {
                return positionTypeEnum;
            }
        }
        QMonitor.recordOne("get_group_enum_error");
        return null;
    }
}
