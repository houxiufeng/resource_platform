package com.qunar.marketing.resource.platform.position.schedule;


import com.qunar.marketing.resource.platform.position.service.ResourcePositionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import qunar.tc.qschedule.config.QSchedule;
import qunar.tc.schedule.Parameter;


/**
 * 资源位数据库与缓存数据数据一致性校验器
 */
@Component
@Slf4j
public class ResourcePositionConsistencyChecker {
    @Autowired
    private ResourcePositionService resourcePositionService;

    @QSchedule("mkt.resource.platform.position.consistency.check")
    public void run(Parameter parameter) throws Exception {
        resourcePositionService.cacheConsistencyCheck();
    }

}
