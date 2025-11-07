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
public class SuccessServiceImpl implements StatusUpdateService {
    @Resource
    OaAuditInvoker oaAuditInvoker;
    @Resource
    private MybatisManager mybatisManager;


    @Override
    public Boolean updateStatus(UpdateStatusParam updateStatusParam) throws ServiceException {
        PromoteActivityHistoryDomain promoteActivityHistoryDomain = updateStatusParam.getPromoteActivityHistoryDomain();
        if (!promoteActivityHistoryDomain.getStatus().equals(ActivityStatusEnum.APPROVING.getCode())) {
            throw new ServiceException(ErrorEnum.UPDATE_STATUS_NOT_CORRECT.getCode(), ErrorEnum.UPDATE_STATUS_NOT_CORRECT.getMessage());
        }

        AuditStatusEnum flowOrderStatus = oaAuditInvoker.getFlowOrderStatus(promoteActivityHistoryDomain.getProcessId());
        if (flowOrderStatus == null) {
            throw new ServiceException(ErrorEnum.ACTIVITY_FLOW_ID_IS_NULL.getCode(), ErrorEnum.ACTIVITY_FLOW_ID_IS_NULL.getMessage());
        }
        if (flowOrderStatus != AuditStatusEnum.PASS) {
            throw new ServiceException(ErrorEnum.AUDIT_STATUS_NOT_CORRECT.getCode(), ErrorEnum.AUDIT_STATUS_NOT_CORRECT.getMessage());
        }

        PromoteActivityHistoryDomain build = PromoteActivityHistoryDomain.builder().status(ActivityStatusEnum.SUCCESS.getCode()).id(promoteActivityHistoryDomain.getId()).build();
        return mybatisManager.updateByPrimaryKeySelective(build) > 0;
    }


}
