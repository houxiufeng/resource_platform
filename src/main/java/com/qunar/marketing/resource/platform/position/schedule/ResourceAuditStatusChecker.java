package com.qunar.marketing.resource.platform.position.schedule;


import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.enums.AuditStatusEnum;
import com.qunar.marketing.resource.platform.common.invoker.OaAuditInvoker;
import com.qunar.marketing.resource.platform.common.support.MybatisManager;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityHistoryDomain;
import com.qunar.marketing.resource.platform.position.enums.ActivityStatusEnum;
import com.qunar.marketing.resource.platform.position.model.dto.UpdateStatusDto;
import com.qunar.marketing.resource.platform.position.service.ActivityService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.stereotype.Component;
import qunar.tc.qschedule.config.QSchedule;
import qunar.tc.schedule.Parameter;

import javax.annotation.Resource;
import java.util.List;


/**
 * @author yunhe.wei
 * 定时任务查看所有审核中的任务，如果查询审核完成但是数据库状态未修改，进行替换
 */
@Component
@Slf4j
public class ResourceAuditStatusChecker {
    @Resource
    ActivityService activityService;
    @Resource
    private MybatisManager mybatisManager;
    @Resource
    OaAuditInvoker oaAuditInvoker;

    @QSchedule("mkt.resource.platform.resource.audit.resource")
    public void run(Parameter parameter) throws Exception {
        // 查询审核中的所有数据 鉴于审核中的任务不会太多不做分页
        List<PromoteActivityHistoryDomain> select = mybatisManager.selectActivityHistory(PromoteActivityHistoryDomain.builder().status(ActivityStatusEnum.APPROVING.getCode()).build());
        if (select == null) {
            return;
        }
        select.forEach(this::updateStatus);
    }

    private void updateStatus(PromoteActivityHistoryDomain promoteActivityHistoryDomain) {
        try {
            if (StringUtils.isBlank(promoteActivityHistoryDomain.getProcessId())) {
                log.error("审批中的任务流水号为空，PromoteActivityHistoryDomain：{}", JsonUtils.toJson(promoteActivityHistoryDomain));
                QMonitor.recordOne("approving_activity_flow_id_is_null");
            }
            AuditStatusEnum flowOrderStatus = oaAuditInvoker.getFlowOrderStatus(promoteActivityHistoryDomain.getProcessId());
            if (flowOrderStatus == null) {
                return;
            }
            ActivityStatusEnum activityStatus = AuditStatusEnum.getActivityStatus(flowOrderStatus);
            if (activityStatus == null) {
                return;
            }

            activityService.updateStatusLock(UpdateStatusDto.builder().code(promoteActivityHistoryDomain.getCode()).version(promoteActivityHistoryDomain.getVersion()).targetActivityStatusEnum(activityStatus).build(), null);
        } catch (Exception e) {
            log.error("活动状态更新定时任务报错 promoteActivityHistoryDomain:{}", JsonUtils.toJson(promoteActivityHistoryDomain), e);
            QMonitor.recordOne("resource_audit_status_check_error");
        }
    }
}
