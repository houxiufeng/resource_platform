package com.qunar.marketing.resource.platform.common.invoker;

import com.qunar.market.util.FeiShuUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QMapConfig;

import java.util.Set;

/**
 * 飞书发消息
 */
@Slf4j
@Component
public class FeiShuInvoker {

    @QMapConfig(value = "invoker.properties", key = "fei_shu_message_robot_name", defaultValue = "mkt_resource_platform_robot")
    private static String feiShuMessageRobotName;

    @QMapConfig(value = "invoker.properties", key = "fei_shu_message_x_system_token", defaultValue = "mkt_resource_platform:77df79897110951a754dd39de25a4b79")
    private static String feiShuMessageXSystemToken;


    public void sendFsToPerson(Set<String> persons, String content) {
        FeiShuUtil.sendSingleMessage(persons, feiShuMessageRobotName, content, feiShuMessageXSystemToken);
    }

    public void sendFsToGroup(Set<String> groupIds, String content) {
        FeiShuUtil.sendGroupMessage(groupIds, feiShuMessageRobotName, content, feiShuMessageXSystemToken);
    }

}
