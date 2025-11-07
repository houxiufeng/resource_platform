package com.qunar.marketing.resource.platform.position.enums;

import com.qunar.flight.qmonitor.QMonitor;
import lombok.Getter;

/**
 * @author yunhe.wei
 */

@Getter
public enum ActivityStatusEnum {
    DRAFT("draft", "草稿", "draftServiceImpl"),
    APPROVING("approving", "审批中", "approvingServiceImpl"),
    REJECTED("rejected", "审批拒绝", "rejectServiceImpl"),
    SUCCESS("success", "审批成功", "successServiceImp"),
    ONLINE("online", "已上线", "onlineServiceImpl"),
    OFFLINE("offline", "已下线", "serviceName"),
    DELETED("deleted", "已删除", "deleteServiceImpl"),
    GRAY("gray", "灰度中", "grayServiceImpl");

    private String code;
    private String desc;
    private String serviceName;

    ActivityStatusEnum(String code, String desc, String serviceName) {
        this.code = code;
        this.desc = desc;
        this.serviceName = serviceName;
    }

    public static ActivityStatusEnum getEnumByCode(String code) {
        for (ActivityStatusEnum typeEnum : ActivityStatusEnum.values()) {
            if (typeEnum.getCode().equals(code)) {
                return typeEnum;
            }
        }
        QMonitor.recordOne("get_activity_status_enum_error");
        return null;
    }

    public String getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }
}
