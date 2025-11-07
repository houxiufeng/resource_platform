package com.qunar.marketing.resource.platform.position.schedule;


import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.marketing.resource.platform.position.domain.ResourcePositionDomain;
import com.qunar.marketing.resource.platform.position.service.ActivityService;
import com.qunar.marketing.resource.platform.position.service.ResourcePositionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import qunar.tc.qschedule.config.QSchedule;
import qunar.tc.schedule.Parameter;

import java.util.List;


/**
 * 校验资源位以及其下的可用活动的数据一致性，并保持一致，以及报警
 */
@Component
@Slf4j
public class ActivityHistoryConsistencyChecker {

    @Autowired
    private ActivityService activityService;

    @Autowired
    private ResourcePositionService resourcePositionService;


    @QSchedule("mkt.resource.platform.activity.history.consistency.check")
    public void run(Parameter parameter) throws Exception {
        log.info("开始同步资源位下活动信息到缓存");
        //查询所有的资源位
        List<ResourcePositionDomain> resourcePositionDomainList = resourcePositionService.selectAllPosition();
        for (ResourcePositionDomain resourcePositionDomain : resourcePositionDomainList) {
            try {
                //校验资源位以及其下的可用活动的数据一致性，并保持一致，以及报警
                activityService.cacheConsistencyCheck(resourcePositionDomain);
            } catch (Throwable throwable) {
                QMonitor.recordOne("cacheConsistencyCheck_activity_error");
                log.error("cacheConsistencyCheck_activity error", throwable);
                //抛出异常，让调度系统重新调度
                throw new RuntimeException(throwable);
            }
        }

    }

}
