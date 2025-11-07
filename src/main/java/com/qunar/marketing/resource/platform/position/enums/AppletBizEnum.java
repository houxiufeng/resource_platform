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
public enum AppletBizEnum {

    /**
     * 机票
     */
    FLIGHT("FLIGHT", "机票"),

    /**
     * 酒店
     */
    HOTEL("HOTEL", "酒店"),

    /**
     * 火车票
     */
    TRAIN("TRAIN", "火车票"),

    /**
     * 门票
     */
    TICKET("TICKET", "门票"),

    /**
     * 度假
     */
    VACATION("VACATION", "度假"),

    /**
     * 未知
     */
    ALL("ALL", "全部");

    /**
     * 编号
     */
    private final String code;

    /**
     * 描述
     */
    private final String des;

    public static AppletBizEnum getEnumByCode(String code) {
        for (AppletBizEnum appletBizEnum : AppletBizEnum.values()) {
            if (appletBizEnum.getCode().equals(code)) {
                return appletBizEnum;
            }
        }
        QMonitor.recordOne("get_applet_biz_enum_error");
        return null;
    }


}
