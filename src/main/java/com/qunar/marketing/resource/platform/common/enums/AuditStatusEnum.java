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
public enum AuditStatusEnum {
    PASS(0, "已完成"),
    AUDIT(1, "待审批"),
    ROLL_BACK(2, "撤销"),
    DRAFT(3, "草稿"),
    REJECT(5, "拒绝"),
    UN_KNOWN(-1, "未知"),
    ;


    private int code;
    private String desc;

    public static AuditStatusEnum ofValue(int code) {
        for (AuditStatusEnum auditEnum : AuditStatusEnum.values()) {
            if (auditEnum.getCode() == code) {
                return auditEnum;
            }
        }
        QMonitor.recordOne("identity_get_fail");
        return AuditStatusEnum.UN_KNOWN;
    }
    public static ActivityStatusEnum getActivityStatus(AuditStatusEnum auditStatusEnum){
        if(auditStatusEnum.equals(AuditStatusEnum.PASS)){
            return ActivityStatusEnum.SUCCESS;
        }
        if(auditStatusEnum.equals(AuditStatusEnum.ROLL_BACK)){
            return ActivityStatusEnum.DRAFT;
        }
        if(auditStatusEnum.equals(AuditStatusEnum.REJECT)){
            return ActivityStatusEnum.REJECTED;
        }
        return null;
    }
}
