package com.qunar.marketing.resource.platform.position.mq;

import com.qunar.marketing.resource.platform.position.domain.PromoteActivityHistoryDomain;
import com.qunar.marketing.resource.platform.position.engine.GobrsFacade;
import com.qunar.marketing.resource.platform.position.enums.ActivityStatusEnum;
import com.qunar.marketing.resource.platform.position.service.ActivityService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import qunar.tc.qmq.Message;
import qunar.tc.qmq.consumer.annotation.QmqConsumer;

@Component
@Slf4j
public class PromoteActivityChangeListener {

    @Autowired
    private ActivityService activityService;

    @Autowired
    private GobrsFacade gobrsFacade;

    @QmqConsumer(prefix = "${flight.user.operation.activity.change.subject}")
    public void onMessage(Message message) {
        String activityCode = message.getStringProperty("activityCode");
        Integer version = message.getIntProperty("version");
        System.out.println("收到活动变更消息");
        log.info("收到活动变更消息 activityCode:{} version:{}", activityCode, version);
        loadRule(activityCode, version);
    }

    public void loadRule(String activityCode, Integer version) {
        PromoteActivityHistoryDomain activityHistoryDomain = activityService.getOneByActivityCodeAndVersion(activityCode, version);
        ActivityStatusEnum activityStatusEnum = ActivityStatusEnum.getEnumByCode(activityHistoryDomain.getStatus());
        // 不判断活动状态
        gobrsFacade.loadRule(activityCode, version, true);
        log.warn("活动发生变更，非可用状态 code:{} version:{} status:{}", activityCode, version, activityStatusEnum);
    }
}
