package com.qunar.marketing.resource.platform.common.enums;

import com.qunar.flight.qmonitor.QMonitor;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.apache.commons.lang3.StringUtils;

/**
 * 身份枚举
 * @author yunhe.wei
 */
@Getter
@AllArgsConstructor
public enum DivisionTypeEnum {

    /**
     * 用户名
     */
    USER_NAME("USERNAME", "用户名"),

    /**
     * APP_UID 分流
     */
    APP_UID("APP_UID", "APP_UID 分流"),

    /**
     * OPENID 分流
     */
    OPENID("OPENID", "OPENID 分流"),
    /**
     * APP_GID 分流
     */
    APP_GID("APP_GID", "APP安装包ID分流"),
    /**
     * 未知
     */
    UN_KNOWN("unKnown", "未知"),


    ;

    /**
     * 编号
     */
    private final String code;

    /**
     * 描述
     */
    private final String des;

    public static DivisionTypeEnum ofValue(String code) {
        if(StringUtils.isBlank(code)){
            QMonitor.recordOne("identity_division_type_fail");
            return DivisionTypeEnum.UN_KNOWN;
        }
        for (DivisionTypeEnum divisionTypeEnum : DivisionTypeEnum.values()) {
            if (divisionTypeEnum.getCode().equals(code)) {
                return divisionTypeEnum;
            }
        }
        QMonitor.recordOne("identity_division_type_fail");
        return DivisionTypeEnum.UN_KNOWN;
    }
}
