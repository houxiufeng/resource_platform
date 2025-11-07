package com.qunar.marketing.resource.platform.api.invoker;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

/**
 * 会员系统判断是否弹框
 */
@Slf4j
@Component
@DependsOn("invokerConfig")
public class MemberSysPopDqInvoker extends BaseDataQueryInvoker<Boolean, Map<String, String>> {

    private static final String USERNAME = "userName";

    @Override
    public Map<String, String> buildParamToMap(Map<String, String> params) throws Exception {
        return params;
    }

    @Override
    public String buildParamToJson(Map<String, String> params) throws Exception {
        return null;
    }

    @Override
    public Boolean parseResult(Map<String, String> params, String response) throws Exception {
        MemberSysPopResponse memberSysPopResponse = JsonUtils.fromJson(response, MemberSysPopResponse.class);
        if (memberSysPopResponse == null || memberSysPopResponse.getStatus() != 0) {
            return false;
        }
        Boolean data = memberSysPopResponse.getData();
        QMonitor.recordOne("MemberSysPopDqInvoker_result", ImmutableMap.of("result", data+""));
        log.info("MemberSysPopDqInvoker_success, param={}, result={}", params, data);
        return data;
    }

    @Override
    public String getCacheKey(Map<String, String> params) {
        return params.get(USERNAME);
    }

    public boolean showPop(String userName) {
        Map<String, String> param = Maps.newHashMap();
        param.put(USERNAME, userName);
        Boolean b = Optional.ofNullable(query(param)).orElseGet(() -> {
            QMonitor.recordOne("MemberSysPopDqInvoker_result_null");
            log.error("MemberSysPopDqInvoker_result_null, userName={}", userName);
            return false;
        });
        log.info("MemberSysPopDqInvoker_result, userName={}, result={}", userName, b);
        return b;
    }

    @Data
    private static class MemberSysPopResponse {

        private Boolean ret;

        private Integer status;

        private String message;

        private Boolean data;
    }
}
