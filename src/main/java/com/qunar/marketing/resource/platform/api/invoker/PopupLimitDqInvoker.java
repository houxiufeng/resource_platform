package com.qunar.marketing.resource.platform.api.invoker;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.model.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 公共接口判断弹框频次
 */
@Slf4j
@Component
@DependsOn("invokerConfig")
public class PopupLimitDqInvoker extends BaseDataQueryInvoker<Boolean, Map<String, String>> {

    private static final String USERNAME = "username";
    private static final String PAGE = "page";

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
        ApiResponse<Boolean> reqLimitResponse = JsonUtils.fromJson(response, JsonUtils.buildParametricType(ApiResponse.class, Boolean.class));
        if (reqLimitResponse == null || reqLimitResponse.getCode() != 0) {
            return true;
        }
        Boolean data = reqLimitResponse.getData();
        QMonitor.recordOne("PopupLimitDqInvoker_result", ImmutableMap.of("result", data+""));
        log.info("queryPopupLimit_success, param:{}, result:{}", params, data);
        return data;
    }

    @Override
    public String getCacheKey(Map<String, String> params) {
        return String.format("%s_%s", params.get(USERNAME), params.get(PAGE));
    }

    public boolean queryPopupLimit(String uid, String page) {
        Map<String, String> param = Maps.newHashMap();
        param.put(USERNAME, uid);
        param.put(PAGE, page);
        Boolean b = query(param);
        if (b == null) {
            QMonitor.recordOne("PopupLimitDqInvoker_result_null");
            log.error("PopupLimitDqInvoker_result_null, uid:{}, page:{}", uid, page);
            return true;
        }
        return b;
    }
}
