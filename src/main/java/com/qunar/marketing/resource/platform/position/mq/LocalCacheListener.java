package com.qunar.marketing.resource.platform.position.mq;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.support.SystemCacheManager;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import qunar.tc.qmq.Message;
import qunar.tc.qmq.consumer.annotation.QmqConsumer;

import javax.annotation.Resource;

@Component
@Slf4j
public class LocalCacheListener {

    @Resource
    private SystemCacheManager systemCacheManager;

    @QmqConsumer(prefix = "${sync.local.cache.subject}", consumerGroup = "", isBroadcast = true)
    public void onMessage(Message message) {
        log.info("receive local cache message：{}", JsonUtils.toJson(message));
        try {
            String key = message.getStringProperty("key");
            String value = message.getStringProperty("value");
            if (StringUtils.isNotBlank(key)) {
                systemCacheManager.setLocalCache(key, value);
            }
        } catch (Exception e) {
            log.error("local_cache_message_process_error", e);
            QMonitor.recordOne("local_cache_message_process_error");
        }
    }
}




