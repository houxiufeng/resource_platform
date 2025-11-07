package com.qunar.marketing.resource.platform.position.service.status;

import com.qunar.market.exception.ServiceException;
import com.qunar.marketing.resource.platform.common.enums.AuditStatusEnum;
import com.qunar.marketing.resource.platform.common.enums.ErrorEnum;
import com.qunar.marketing.resource.platform.common.invoker.OaAuditInvoker;
import com.qunar.marketing.resource.platform.common.support.MybatisManager;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityHistoryDomain;
import com.qunar.marketing.resource.platform.position.enums.ActivityStatusEnum;
import com.qunar.marketing.resource.platform.position.model.UpdateStatusParam;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 目标是审核中，提交任务到审核系统
 *
 * @author yunhe.wei
 */
@Service
public class DraftServiceImpl implements StatusUpdateService {
    @Resource
    OaAuditInvoker oaAuditInvoker;
    @Resource
    private MybatisManager mybatisManager;

    @Override
    public Boolean updateStatus(UpdateStatusParam updateStatusParam) throws ServiceException {
        // 下线状态，线上状态，审批中 不能修改为草稿状态
        PromoteActivityHistoryDomain promoteActivityHistoryDomain = updateStatusParam.getPromoteActivityHistoryDomain();
        if (promoteActivityHistoryDomain.getStatus().equals(ActivityStatusEnum.ONLINE.getCode()) ||
                promoteActivityHistoryDomain.getStatus().equals(ActivityStatusEnum.OFFLINE.getCode())) {
            throw new ServiceException(ErrorEnum.UPDATE_STATUS_NOT_CORRECT.getCode(), ErrorEnum.UPDATE_STATUS_NOT_CORRECT.getMessage());
        }
        // 如果是审批中需要特殊处理，审核状态该是撤销才能修改为草稿。
        if (promoteActivityHistoryDomain.getStatus().equals(ActivityStatusEnum.APPROVING.getCode())) {
            AuditStatusEnum flowOrderStatus = oaAuditInvoker.getFlowOrderStatus(promoteActivityHistoryDomain.getProcessId());
            if (flowOrderStatus == null) {
                throw new ServiceException(ErrorEnum.ACTIVITY_FLOW_ID_IS_NULL.getCode(), ErrorEnum.ACTIVITY_FLOW_ID_IS_NULL.getMessage());
            }
            if (flowOrderStatus != AuditStatusEnum.ROLL_BACK) {
                throw new ServiceException(ErrorEnum.AUDIT_STATUS_NOT_CORRECT.getCode(), ErrorEnum.AUDIT_STATUS_NOT_CORRECT.getMessage());
            }
        }
        PromoteActivityHistoryDomain build = PromoteActivityHistoryDomain.builder().status(ActivityStatusEnum.DRAFT.getCode()).id(promoteActivityHistoryDomain.getId()).build();
        return mybatisManager.updateByPrimaryKeySelective(build) > 0;
    }


}
