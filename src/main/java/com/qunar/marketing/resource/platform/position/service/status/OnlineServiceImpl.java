package com.qunar.marketing.resource.platform.position.service.status;

import com.qunar.market.exception.ServiceException;
import com.qunar.marketing.resource.platform.common.enums.ErrorEnum;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityHistoryDomain;
import com.qunar.marketing.resource.platform.position.enums.ActivityStatusEnum;
import com.qunar.marketing.resource.platform.position.model.UpdateStatusParam;
import com.qunar.marketing.resource.platform.position.service.ActivityService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 目标是下线状态
 *
 * @author yunhe.wei
 */
@Service
public class OnlineServiceImpl implements StatusUpdateService {
    @Resource
    ActivityService activityService;

    @Override
    public Boolean updateStatus(UpdateStatusParam updateStatusParam) throws ServiceException {
        // 状态为灰度和下线的才能上线  灰度上线 回滚将下线变为上线
        PromoteActivityHistoryDomain promoteActivityHistoryDomain = updateStatusParam.getPromoteActivityHistoryDomain();
        if (!(promoteActivityHistoryDomain.getStatus().equals(ActivityStatusEnum.GRAY.getCode()) || promoteActivityHistoryDomain.getStatus().equals(ActivityStatusEnum.OFFLINE.getCode()))) {
            throw new ServiceException(ErrorEnum.UPDATE_STATUS_NOT_CORRECT.getCode(), ErrorEnum.UPDATE_STATUS_NOT_CORRECT.getMessage());
        }
        //都要审批通过的才能上线 TODO 这个地方要查询一下审批状态
        // 先下线在上线
        PromoteActivityHistoryDomain onlinePromoteActivity = activityService.selectOnePromoteActivityHistoryActivity((PromoteActivityHistoryDomain.builder().status(ActivityStatusEnum.OFFLINE.getCode()).code(promoteActivityHistoryDomain.getCode()).build()));
        if (onlinePromoteActivity == null) {
            throw new ServiceException(ErrorEnum.GET_ONLINE_ACTIVITY_NULL.getCode(), ErrorEnum.GET_ONLINE_ACTIVITY_NULL.getMessage());
        }

        PromoteActivityHistoryDomain promoteActivity = PromoteActivityHistoryDomain.builder().status(ActivityStatusEnum.ONLINE.getCode()).id(promoteActivityHistoryDomain.getId()).build();
        PromoteActivityHistoryDomain online = PromoteActivityHistoryDomain.builder().status(ActivityStatusEnum.OFFLINE.getCode()).id(onlinePromoteActivity.getId()).build();
        boolean update = activityService.update(promoteActivity, online);
        if (update) {
            activityService.updateResourceRedis(promoteActivity.getResourceCode(), promoteActivity.getCode());
        }
        return update;
    }

}
