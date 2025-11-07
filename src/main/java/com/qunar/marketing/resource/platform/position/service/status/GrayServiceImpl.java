package com.qunar.marketing.resource.platform.position.service.status;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.exception.ServiceException;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.enums.ErrorEnum;
import com.qunar.marketing.resource.platform.common.support.MybatisManager;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityHistoryDomain;
import com.qunar.marketing.resource.platform.position.enums.ActivityStatusEnum;
import com.qunar.marketing.resource.platform.position.model.UpdateStatusParam;
import com.qunar.marketing.resource.platform.position.service.ActivityService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 目标是下线状态
 *
 * @author yunhe.wei
 */
@Service
@Slf4j
public class GrayServiceImpl implements StatusUpdateService {
    private final static Integer RATE_MAX = 99;
    private final static Integer RATE_MIN = 1;
    @Resource
    private MybatisManager mybatisManager;
    @Resource
    ActivityService activityService;

    @Override
    public Boolean updateStatus(UpdateStatusParam updateStatusParam) throws ServiceException {
        // 只有审批成功的才能灰度
        PromoteActivityHistoryDomain activityHistoryDomain = updateStatusParam.getPromoteActivityHistoryDomain();
        if (!activityHistoryDomain.getStatus().equals(ActivityStatusEnum.SUCCESS.getCode())) {
            throw new ServiceException(ErrorEnum.UPDATE_STATUS_NOT_CORRECT.getCode(), ErrorEnum.UPDATE_STATUS_NOT_CORRECT.getMessage());
        }
//        // 检验灰度比列
//        Integer rate = promoteActivityHistoryDomain.getGrayRate();
//        if (rate == null || rate < RATE_MIN || rate > RATE_MAX) {
//            throw new ServiceException(ErrorEnum.GRAY_RATE_NOT_CORRECT.getCode(), ErrorEnum.GRAY_RATE_NOT_CORRECT.getMessage());
//        }
        // todo
        PromoteActivityHistoryDomain build = PromoteActivityHistoryDomain.builder().status(ActivityStatusEnum.GRAY.getCode()).id(activityHistoryDomain.getId()).build();
        boolean update = mybatisManager.updateByPrimaryKeySelective(build) > 0;
        PromoteActivityHistoryDomain domain = activityService.getOneByActivityCodeAndVersion(updateStatusParam.getCode(), updateStatusParam.getVersion());
        if (update) {
            activityService.syncActivityHistoryToCache(domain);
            activityService.updateCacheAvailableActivities(activityHistoryDomain.getResourceCode(), activityHistoryDomain.getCode(), activityHistoryDomain.getVersion(), ActivityStatusEnum.getEnumByCode(build.getStatus()));
        } else {
            log.error("更新状态为灰度，影响行数为0，参数：{}", JsonUtils.toJson(updateStatusParam));
            QMonitor.recordOne("activity_update_status_start_gray__error");
        }
        return update;

    }
}
