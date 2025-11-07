package com.qunar.marketing.resource.platform.common.invoker;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.http.AsyncHttpUtil;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.position.enums.QTalkTypeEnum;
import lombok.Builder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QMapConfig;

import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.APP_CODE;

/**
 * qt接口
 * @author xiaokai.lin
 * @date 2024/9/23 20:25
 */
@Slf4j
@Component
public class QTalkInvoker {

    @QMapConfig(value = "invoker.properties", key = "q_talk_url", defaultValue = "http://qtalk.corp.qunar.com/corp/message/send_http_message.qunar")
    private static String qTalkUrl;

    @QMapConfig(value = "invoker.properties", key = "q_talk_timeout", defaultValue = "1000")
    private static long qTalkTimeout;

    /**
     * 发送qt消息
     * @param to      接收方
     * @param content 消息内容
     * @param type    qt类型
     */
    public void sendToQTalk(List<QTalkTo> to, String content, QTalkTypeEnum type) {
        try {
            // 设置参数
            HashMap<String, Object> param = Maps.newHashMap();
            param.put("from", "resource_platform_robot");
            param.put("fromhost", "ejabhost1");
            param.put("auto_reply", "false");
            param.put("type", type.getCode());
            param.put("system", APP_CODE);
            param.put("msgtype", "1");
            param.put("content", content);
            param.put("to", to);
            // 请求接口
            String response = AsyncHttpUtil.syncPostForJson(qTalkUrl, JsonUtils.toJson(param), null, "q_talk", qTalkTimeout);
            QTalkResponse resp = JsonUtils.fromJson(response, QTalkResponse.class);
            // 判断返回
            if (Objects.isNull(resp) || resp.getErrcode() != 0 || !resp.getRet()) {
                log.error("send_to_q_talk_failed, content:{}", content);
                QMonitor.recordOne("send_to_q_talk_failed");
            } else {
                QMonitor.recordOne("send_to_q_talk_success");
            }
        } catch (Exception e) {
            log.error("send_to_q_talk_error, content:{}", content, e);
            QMonitor.recordOne("send_to_q_talk_error");
        }
    }

    /**
     * 发送qt群消息
     *
     * @param groupchatIds qt群id
     * @param content      通知内容
     */
    public void sendQTalkToGroup(List<String> groupchatIds, String content) {
        List<QTalkInvoker.QTalkTo> to = groupchatIds.stream().map(item ->
                        QTalkInvoker.QTalkTo.builder()
                                .host("conference.ejabhost1")
                                .user(item).build())
                .collect(Collectors.toList());
        sendToQTalk(to, content, QTalkTypeEnum.GROUP_CHAT);
    }

    /**
     * 发送qt给个人
     *
     * @param persons qt名列表
     * @param content 通知内容
     */
    public void sendQTalkToPerson(List<String> persons, String content) {
        List<QTalkInvoker.QTalkTo> personTo = persons.stream().map(item ->
                        QTalkInvoker.QTalkTo.builder()
                                .host("ejabhost1")
                                .user(item).build())
                .collect(Collectors.toList());
        sendToQTalk(personTo, content, QTalkTypeEnum.CHAT);
    }

    @Data
    @Builder
    public static class QTalkTo {

        private String user;

        // 单人固定传ejabhost1，群固定传conference.ejabhost1
        private String host;
    }

    @Data
    private static class QTalkResponse {

        private Boolean ret;

        private Integer errcode;

        private String errmsg;

        private Object data;
    }
}
