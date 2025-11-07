package com.qunar.marketing.resource.platform.position.schedule;

import com.qunar.marketing.resource.platform.position.service.ActivityService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import qunar.tc.qschedule.config.QSchedule;
import qunar.tc.schedule.Parameter;

@Component
@Slf4j
public class ActivityGobrsRuleConsistencyChecker {

    @Autowired
    private ActivityService activityService;

    @QSchedule("mkt.resource.platform.activity.rule.consistency.check")
    public void run(Parameter parameter) throws Exception {
        activityService.ruleConsistencyCheck();
    }
}
