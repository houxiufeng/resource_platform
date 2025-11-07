package com.qunar.marketing.resource.platform.position.enums;

import com.qunar.flight.qmonitor.QMonitor;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 小程序业务线枚举
 *
 * @author yunhe.wei
 */
@Getter
@AllArgsConstructor
public enum BdSourceEnum {

    /**
     * 顶端APP
     */
    DING_DUAN_APP("dingduanapp", "顶端APP"),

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

    public static BdSourceEnum getEnumByCode(String code) {
        for (BdSourceEnum bdSourceEnum : BdSourceEnum.values()) {
            if (bdSourceEnum.getCode().equals(code)) {
                return bdSourceEnum;
            }
        }
        QMonitor.recordOne("get_bd_source_enum_error");
        return null;
    }


}
