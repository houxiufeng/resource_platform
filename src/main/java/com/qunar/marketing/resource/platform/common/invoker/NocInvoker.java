package com.qunar.marketing.resource.platform.common.invoker;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.http.AsyncHttpUtil;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.constants.CommonConstant;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QMapConfig;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * noc接口
 * @author xiaokai.lin
 * @date 2024/9/23 21:12
 * @desc https://wiki.corp.qunar.com/confluence/pages/viewpage.action?pageId=230378135
 */
@Slf4j
@Component
public class NocInvoker {

    @QMapConfig(value = "invoker.properties", key = "call_noc_url", defaultValue = "http://event-api.corp.qunar.com/v1/event/push_custom_event")
    private static String callNocUrl;

    @QMapConfig(value = "invoker.properties", key = "call_noc_system", defaultValue = "resource_activity_online")
    private static String callNocSystem;

    @QMapConfig(value = "invoker.properties", key = "call_noc_timeout", defaultValue = "1000")
    private static long callNocTimeout;

    public void sendToNoc(String title, String detail) {
        try {
            // 构建请求头
            Map<String, String> heads = Maps.newHashMap();
            heads.put("X-System-Token", CommonConstant.APP_CODE + ":77df79897110951a754dd39de25a4b79");
            heads.put("X-Tenant","qunar");
            // 构建参数
            Map<String, Object> params = Maps.newHashMap();
            params.put("appcode", Lists.newArrayList(CommonConstant.APP_CODE));
            params.put("event_id", UUID.randomUUID().toString());
            params.put("timestamp",System.currentTimeMillis());
            params.put("system", callNocSystem);
            params.put("msg_type","start-end");
            params.put("bu","marketing");
            // 构建内容
            Map<String, String> infoMap = Maps.newHashMap();
            infoMap.put("title", title);
            infoMap.put("detail", detail);
            params.put("info",infoMap);
            // q请求接口
            String response = AsyncHttpUtil.syncPostForJson(callNocUrl, JsonUtils.toJson(params), heads, "call_noc", callNocTimeout);
            NocResponse nocResponse = JsonUtils.fromJson(response, NocResponse.class);
            if (Objects.isNull(nocResponse) || nocResponse.getErrcode() != 0 || !Objects.equals("success", nocResponse.getMsg())) {
                log.error("send_to_noc_failed, detail:{}", detail);
                QMonitor.recordOne("send_to_noc_failed");
            } else {
                QMonitor.recordOne("send_to_noc_success");
            }
        } catch (Exception e) {
            log.error("send_to_noc_error, detail:{}", detail, e);
            QMonitor.recordOne("send_to_noc_error");
        }
    }

    @Data
    public static class NocResponse {

        private Integer errcode;

        private String msg;

        private String detail;

        private Object data;
    }
}
