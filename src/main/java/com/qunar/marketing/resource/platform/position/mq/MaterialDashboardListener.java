package com.qunar.marketing.resource.platform.position.mq;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.position.handler.es.MaterialDashboardInsertEsHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import qunar.tc.qmq.Message;
import qunar.tc.qmq.consumer.annotation.QmqConsumer;

import javax.annotation.Resource;

import static com.qunar.marketing.resource.platform.position.engine.impl.PositionDeliveryProcessorImpl.materialDashboardSendSwitch;

@Component
@Slf4j
public class MaterialDashboardListener {

    @Resource
    private MaterialDashboardInsertEsHandler materialDashboardInsertEsHandler;

    @QmqConsumer(prefix = "${resource.platform.material.dashboard}", consumerGroup = "mkt_resource_platform.material.dashboard")
    public void onMessage(Message message) {
        QMonitor.recordOne("material_dashboard_message");
        if (!materialDashboardSendSwitch) {
            return;
        }
        try {
            String jsonStr = message.getStringProperty("materialDashboard");
            materialDashboardInsertEsHandler.insertDoc(jsonStr);
        } catch (Exception e) {
            log.error("素材上线状态看板数据处理失败，消息内容：{}", JsonUtils.toJson(message), e);
            QMonitor.recordOne("resource_platform_material_dashboard_process_error");
        }
    }
}




