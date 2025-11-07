package com.qunar.marketing.resource.platform.common.enums;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.marketing.resource.platform.position.enums.ActivityStatusEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author yunhe.wei
 */
@Getter
@AllArgsConstructor
public enum AuditCallbackStatusEnum {
    CONSENT("consent", "同意"),
    REJECT("reject", "拒绝"),
    APPROVING("approving", "审批中"),
    REVOKED("revoked", "撤销"),
    UN_KNOWN("unKnown", "未知"),
    ;


    private final String code;
    private final String desc;

    public static AuditCallbackStatusEnum ofValue(String code) {
        for (AuditCallbackStatusEnum auditEnum : AuditCallbackStatusEnum.values()) {
            if (auditEnum.getCode().equals(code)) {
                return auditEnum;
            }
        }
        QMonitor.recordOne("get_audit_callback_status_enum_fail");
        return AuditCallbackStatusEnum.UN_KNOWN;
    }

    public static ActivityStatusEnum getActivityStatus(AuditCallbackStatusEnum auditCallbackStatusEnum){
        if(auditCallbackStatusEnum.equals(AuditCallbackStatusEnum.CONSENT)){
            return ActivityStatusEnum.SUCCESS;
        }
        if(auditCallbackStatusEnum.equals(AuditCallbackStatusEnum.REJECT)){
            return ActivityStatusEnum.REJECTED;
        }
        if(auditCallbackStatusEnum.equals(AuditCallbackStatusEnum.REVOKED)){
            return ActivityStatusEnum.DRAFT;
        }
        if(auditCallbackStatusEnum.equals(AuditCallbackStatusEnum.APPROVING)){
            return ActivityStatusEnum.APPROVING;
        }
        return null;
    }

}
