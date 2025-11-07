package com.qunar.marketing.resource.platform.position.service;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.exception.ServiceException;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.enums.AuditCallbackStatusEnum;
import com.qunar.marketing.resource.platform.common.enums.AuditStatusEnum;
import com.qunar.marketing.resource.platform.common.enums.ErrorEnum;
import com.qunar.marketing.resource.platform.common.invoker.OaAuditInvoker;
import com.qunar.marketing.resource.platform.common.model.AuditCallbackParam;
import com.qunar.marketing.resource.platform.common.support.MybatisManager;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityHistoryDomain;
import com.qunar.marketing.resource.platform.position.domain.ResourcePositionDomain;
import com.qunar.marketing.resource.platform.position.enums.ActivityStatusEnum;
import com.qunar.marketing.resource.platform.position.enums.PutInEnum;
import com.qunar.marketing.resource.platform.position.service.putin.PutInService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Map;

import static com.qunar.marketing.resource.platform.position.enums.PutInEnum.RESOURCE;

/**
 * @author yunhe.wei
 */
@Service
@Slf4j
public class AuditService {

    @Resource
    private OaAuditInvoker oaAuditInvoker;

    @Resource
    private ActivityService activityService;
    @Resource
    private MybatisManager mybatisManager;

    @Resource
    private Map<String, PutInService> putInServiceMap;

    /**
     * OA审核回调
     * @param auditCallbackParam 回调参数
     * @throws ServiceException  业务异常
     */
    public void resourceAuditCallback(AuditCallbackParam auditCallbackParam) throws ServiceException {
        // 审核状态校验
        AuditCallbackStatusEnum auditCallbackStatusEnum = AuditCallbackStatusEnum.ofValue(auditCallbackParam.getType());
        if (auditCallbackStatusEnum.equals(AuditCallbackStatusEnum.UN_KNOWN)) {
            QMonitor.recordOne("callback_audit_status_error");
            throw new ServiceException(ErrorEnum.CALLBACK_AUDIT_STATUS_ERROR.getCode(), ErrorEnum.CALLBACK_AUDIT_STATUS_ERROR.getMessage());
        }
        ActivityStatusEnum activityStatus = AuditCallbackStatusEnum.getActivityStatus(auditCallbackStatusEnum);
        if (activityStatus == null) {
            QMonitor.recordOne("get_activity_status_error");
            throw new ServiceException(ErrorEnum.GET_ACTIVITY_STATUS_ERROR.getCode(), ErrorEnum.GET_ACTIVITY_STATUS_ERROR.getMessage());
        }
        // 修改活动状态
        boolean activeRes = handleActiveAudit(auditCallbackParam, activityStatus);
        if (activeRes) {
            log.info("active_status_update_success, param:{}", JsonUtils.toJson(auditCallbackParam));
            return;
        }
        // 修改资源位状态
        boolean resourceRes = handleResourceAudit(auditCallbackParam, activityStatus);
        if (resourceRes) {
            log.info("resource_status_update_success, param:{}", JsonUtils.toJson(auditCallbackParam));
            return;
        }
        QMonitor.recordOne("audit_task_status_update_failed");
        throw new ServiceException(ErrorEnum.UPDATE_FAILED.getCode(), ErrorEnum.UPDATE_FAILED.getMessage());
    }

    /**
     * 处理资源位审核
     * @param auditCallbackParam 回调参数
     * @return                   true：更新成功
     */
    private boolean handleResourceAudit(AuditCallbackParam auditCallbackParam, ActivityStatusEnum activityStatus) {
        ResourcePositionDomain condition = ResourcePositionDomain.builder()
                .processId(auditCallbackParam.getUuid()).build();
        ResourcePositionDomain position = mybatisManager.selectResourcePositionOne(condition);
        if (position == null) {
            log.error("handle_audit_process_id_error, param:{}", JsonUtils.toJson(auditCallbackParam));
            QMonitor.recordOne("handle_audit_process_id_error");
            return false;
        }
        // 更新审核结果
        return putInServiceMap.get(RESOURCE.getServiceName()).updateResourceStatus(position, activityStatus);
    }

    /**
     * 处理活动审核
     * @param auditCallbackParam 回调参数
     * @param activityStatus     活动状态
     * @return                   true：更新成功
     */
    private boolean handleActiveAudit(AuditCallbackParam auditCallbackParam, ActivityStatusEnum activityStatus) {
        // 校验OA流水号
        PromoteActivityHistoryDomain activity = PromoteActivityHistoryDomain.builder()
                .processId(auditCallbackParam.getUuid()).build();
        activity = activityService.selectOnePromoteActivityHistoryActivity(activity);
        if (activity == null) {
            log.error("handle_audit_process_id_error, param:{}", JsonUtils.toJson(auditCallbackParam));
            QMonitor.recordOne("handle_audit_process_id_error");
            return false;
        }
        // 状态是审核中
        if (!activity.getStatus().equals(ActivityStatusEnum.APPROVING.getCode())) {
            log.error("handle_audit_status_error, param:{}", JsonUtils.toJson(auditCallbackParam));
            QMonitor.recordOne("handle_audit_status_error");
            return false;
        }
        // 更新审核结果
        return putInServiceMap.get(PutInEnum.getEnumByCode(activity.getAutomatic()).getServiceName()).updateStatus(activity, activityStatus);
    }

    public AuditStatusEnum getFlowOrderStatus(String flowId) {
        return oaAuditInvoker.getFlowOrderStatus(flowId);
    }
}
