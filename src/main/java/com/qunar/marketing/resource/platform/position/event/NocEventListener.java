package com.qunar.marketing.resource.platform.position.event;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityHistoryDomain;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.enums.ActivityEventEnum;
import com.qunar.marketing.resource.platform.position.service.notice.NoticeBaseService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Component
public class NocEventListener {

    @Resource
    private Map<String, NoticeBaseService> noticeServiceMap;

    @QMapConfig(value = "resource.properties", key = "groupchatIds", defaultValue = "2835f5f0a003109f8542d771ee515714")
    public static List<String> groupchatIds;

    @QMapConfig(value = "resource.properties", key = "fsGroupIds", defaultValue = "oc_da8a01595dcd4a05c09a3bda9252cdb5")
    public static Set<String> fsGroupIds;

    @EventListener
    public void listener(NocEvent event) {
        // 获取事件枚举
        PromoteActivityStrategyHistoryDomain strategy = event.getStrategy();
        ActivityEventEnum activityEvent = ActivityEventEnum.getEnumByCode(event.getAction());
        PromoteActivityHistoryDomain activity = (PromoteActivityHistoryDomain) event.getSource();
        if (activityEvent == null) {
            QMonitor.recordOne("activity_event_null");
            return;
        }
        // 进行消息通知
        String service = activityEvent.getService();
        NoticeBaseService noticeService = noticeServiceMap.get(service);
        noticeService.notice(activity, strategy, activityEvent);
    }
}
