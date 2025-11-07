package com.qunar.marketing.resource.platform.position.service.status;

import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.exception.ServiceException;
import com.qunar.market.util.JodaTimeUtils;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.enums.ErrorEnum;
import com.qunar.marketing.resource.platform.common.invoker.OaAuditInvoker;
import com.qunar.marketing.resource.platform.common.model.AuditParam;
import com.qunar.marketing.resource.platform.common.support.MybatisManager;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityHistoryDomain;
import com.qunar.marketing.resource.platform.position.domain.ResourcePositionDomain;
import com.qunar.marketing.resource.platform.position.enums.ActivityStatusEnum;
import com.qunar.marketing.resource.platform.position.enums.PositionStatusEnum;
import com.qunar.marketing.resource.platform.position.enums.StatusUpdateEnum;
import com.qunar.marketing.resource.platform.position.model.UpdateStatusParam;
import com.qunar.marketing.resource.platform.position.service.ResourcePositionService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;

/**
 * 目标是审核中，提交任务到审核系统
 *
 * @author yunhe.wei
 */
@Service
@Slf4j
public class ApprovingServiceImpl implements StatusUpdateService {

    @Resource
    private OaAuditInvoker oaAuditInvoker;

    @Resource
    private MybatisManager mybatisManager;
    @Resource
    private ResourcePositionService resourcePositionService;

    @QMapConfig(value = "resource.properties", key = "auditTemplateVersion", defaultValue = "9")
    private static String auditTemplateVersion;

    @QMapConfig(value = "resource.properties", key = "auditTemplateKey", defaultValue = "mefae3ed2268695c2c95f07159c054d73")
    private static String auditTemplateKey;
    @QMapConfig(value = "resource.properties", key = "all_enable_audit", defaultValue = "true")
    private static boolean allEnableAudit;

    @Override
    public Boolean updateStatus(UpdateStatusParam updateStatusParam) throws ServiceException {
        return updateStatusParam.getType().equals(StatusUpdateEnum.RESOURCE.getCode()) ?
                updateResourceStatus(updateStatusParam) :
                updateActiveStatus(updateStatusParam);
    }

    /**
     * 更新资源位状态
     * @param updateStatusParam 参数
     * @return                  true:更新成功
     * @throws ServiceException 业务异常
     */
    public Boolean updateResourceStatus(UpdateStatusParam updateStatusParam) throws ServiceException {
        // 构建认证参数
        ResourcePositionDomain position = this.getResourcePosition(updateStatusParam.getCode());
        AuditParam auditParam = buildAuditParam(updateStatusParam.getMoFangUser().getUserId());
        // 构建审核参数
        String updateReason = updateStatusParam.getUpdateReason();
        Map<String, String> paramMap = Maps.newHashMap();
        paramMap.put("内容详情", this.buildContentUrl());
        paramMap.put("资源位名称", position.getName());
        paramMap.put("活动名称", position.getName());
        paramMap.put("开始时间", updateReason);
        paramMap.put("结束时间", updateReason);
        paramMap.put("变更内容", updateReason);
        paramMap.put("变更原因", updateReason);
        String qtName = updateStatusParam.getMoFangUser().getUserId();
        paramMap.put("审批人", mergeAuditor(position.getResponsiblePerson(), resourcePositionService.getDefaultResponsible(), qtName));
        auditParam.setFormDatas(paramMap);
        // 发起审批流程
        String flowId = oaAuditInvoker.startFlowOrder(auditParam);
        if (StringUtils.isBlank(flowId)) {
            callbackResourceStatus(position);
            throw new ServiceException(ErrorEnum.START_FLOW_ORDER_ERROR.getCode(), ErrorEnum.START_FLOW_ORDER_ERROR.getMessage());
        }
        // 更新OA流水号
        ResourcePositionDomain condition = ResourcePositionDomain.builder().id(position.getId()).processId(flowId).build();
        int oaSuccess = mybatisManager.updateByPrimaryKeySelective(condition);
        if (oaSuccess == 0) {
            callbackResourceStatus(position);
            return false;
        }
        return true;
    }

    /**
     * 更新活动状态
     * @param updateStatusParam 参数
     * @return                  true:更新成功
     * @throws ServiceException 业务异常
     */
    public Boolean updateActiveStatus(UpdateStatusParam updateStatusParam) throws ServiceException {
        // 资源位删除审核也走该方法
        PromoteActivityHistoryDomain promoteActivityHistoryDomain = updateStatusParam.getPromoteActivityHistoryDomain();
        if (!promoteActivityHistoryDomain.getStatus().equals(ActivityStatusEnum.DRAFT.getCode())) {
            throw new ServiceException(ErrorEnum.UPDATE_STATUS_NOT_CORRECT.getCode(), ErrorEnum.UPDATE_STATUS_NOT_CORRECT.getMessage());
        }
        // 提交审核
        String flowId = this.startFlowOrder(updateStatusParam);
        if (StringUtils.isBlank(flowId)) {
            throw new ServiceException(ErrorEnum.START_FLOW_ORDER_ERROR.getCode(), ErrorEnum.START_FLOW_ORDER_ERROR.getMessage());
        }
        // 更新数据
        PromoteActivityHistoryDomain build = PromoteActivityHistoryDomain.builder().processId(flowId).status(ActivityStatusEnum.APPROVING.getCode()).id(promoteActivityHistoryDomain.getId()).build();
        return mybatisManager.updateByPrimaryKeySelective(build) > 0;
    }

    /**
     * 发起OA流程
     * @param updateStatusParam 参数
     * @return                  OA流水号
     * @throws ServiceException 业务异常
     */
    public String startFlowOrder(UpdateStatusParam updateStatusParam) throws ServiceException {
        // 根据参数查询提交审核任务需要的参数
        PromoteActivityHistoryDomain promoteActivityHistoryDomain = updateStatusParam.getPromoteActivityHistoryDomain();
        ResourcePositionDomain resourcePosition = this.getResourcePosition(promoteActivityHistoryDomain.getResourceCode());
        AuditParam auditParam = buildAuditParam(updateStatusParam.getMoFangUser().getUserId());
        // 侯建参数
        Map<String, String> paramMap = Maps.newHashMap();
        paramMap.put("资源位名称", resourcePosition.getName());
        paramMap.put("活动名称", promoteActivityHistoryDomain.getName());
        paramMap.put("开始时间", JodaTimeUtils.format(promoteActivityHistoryDomain.getStartTime(), JodaTimeUtils.FORMAT_YYYY_MM_DD_HH_MM_SS));
        paramMap.put("结束时间", JodaTimeUtils.format(promoteActivityHistoryDomain.getEndTime(), JodaTimeUtils.FORMAT_YYYY_MM_DD_HH_MM_SS));
        paramMap.put("变更内容", JsonUtils.toJson(promoteActivityHistoryDomain));
        paramMap.put("变更原因", updateStatusParam.getUpdateReason());
        paramMap.put("内容详情", this.buildContentUrl());
        paramMap.put("审批人", mergeAuditor(resourcePosition.getResponsiblePerson(), resourcePositionService.getDefaultResponsible(), updateStatusParam.getMoFangUser().getUserId()));
        auditParam.setFormDatas(paramMap);
        // 调用OaAuditInvoker进行审核任务提交
        return oaAuditInvoker.startFlowOrder(auditParam);
    }

    /**
     * 合并审批人,默认的管理员应该对所有的资源位都有权限
     * beta环境可以自己审核自己，正式环境需要去掉当前提交人，不能自己审核自己。
     * @param responsiblePerson
     * @param admins
     * @return
     */
    private String mergeAuditor(String responsiblePerson, String admins, String qtName) {
        Set<String> set = Sets.newHashSet();
        if (StringUtils.isNotBlank(responsiblePerson)) {
            set.addAll(Arrays.asList(responsiblePerson.split(";")));
        }
        if (StringUtils.isNotBlank(admins)) {
            set.addAll(Arrays.asList(admins.split(";")));
        }
        if (!allEnableAudit) {
            set.remove(qtName);
        }
        return String.join(",", set);

    }

    /**
     * 回滚资源位状态
     * @param position 资源位信息
     */
    private void callbackResourceStatus(ResourcePositionDomain position) {
        position.setStatus(PositionStatusEnum.NORMAL.getCode());
        int statusSuccess = mybatisManager.updateByPrimaryKeySelective(position);
        log.error("update_resource_status_process_id_error, position:{}", JsonUtils.toJson(position));
        QMonitor.recordOne("update_resource_status_callback_result_" + statusSuccess);
    }

    /**
     * 获取资源位信息
     * @param code              资源位code
     * @return                  资源位信息
     * @throws ServiceException 业务异常
     */
    private ResourcePositionDomain getResourcePosition(String code) throws ServiceException {
        ResourcePositionDomain position = resourcePositionService.selectOneByCode(code);
        if (position == null) {
            throw new ServiceException(ErrorEnum.GET_RESOURCE_NULL.getCode(), ErrorEnum.GET_RESOURCE_NULL.getMessage());
        }
        return position;
    }

    /**
     * 构建认证参数
     * @param userId qtName
     * @return       认证参数
     */
    private AuditParam buildAuditParam(String userId) {
        AuditParam auditParam = new AuditParam();
        auditParam.setAppCode("mkt_user_operation");
        auditParam.setVersion(auditTemplateVersion);
        auditParam.setFormKey(auditTemplateKey);
        auditParam.setCurrentUserId(userId);
        return auditParam;
    }

    /**
     * 活动信息链接 todo 有时间加上？
     * @return 调整url
     */
    private String buildContentUrl() {
        // todo 构建跳转url
        return null;
    }
}
