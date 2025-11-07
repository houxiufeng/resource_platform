package com.qunar.marketing.resource.platform.api.invoker;

import com.google.common.collect.Maps;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.model.InterfaceResponse;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.DependsOn;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 门票banner调用
 */
@Slf4j
@Component
@DependsOn("invokerConfig")
public class TicketBannerDqInvoker extends BaseDataQueryInvoker<String, Map<String, String>> {

    @Override
    public Map<String, String> buildParamToMap(Map<String, String> params) throws Exception {
        return params;
    }

    @Override
    public String buildParamToJson(Map<String, String> params) throws Exception {
        return JsonUtils.toJson(params);
    }

    @Override
    public String parseResult(Map<String, String> params, String response) throws Exception {
        InterfaceResponse<String> interfaceCallResp = JsonUtils.fromJson(response, JsonUtils.buildParametricType(InterfaceResponse.class, String.class));
        if (interfaceCallResp == null || interfaceCallResp.getCode() != 0) {
            log.info("TicketBannerDqInvoker result failed, response={}, params={}", response, params);
            return null;
        }
        log.info("TicketBannerDqInvoker result={}", interfaceCallResp.getData());
        return interfaceCallResp.getData();
    }

    @Override
    public String getCacheKey(Map<String, String> params) {
        return CommonUtils.mapToSortedString(params);
    }

    //参数例子：目前在用的 bizLine=train&bizType=oneWay
    public String queryBannerImg(String userName, String departure, String arrival, String bizLine, String bizType) {
        Map<String, String> paramMap = Maps.newHashMap();
        paramMap.put("userName", userName);
        paramMap.put("departure", departure);
        paramMap.put("arrival", arrival);
        paramMap.put("bizLine", bizLine);
        paramMap.put("bizType", bizType);
        return query(paramMap);
    }
}
