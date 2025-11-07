package com.qunar.marketing.resource.platform.api.invoker;

import com.google.common.collect.ImmutableMap;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.http.BaseResult;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.position.model.dto.TaggerDataDto;

import org.apache.commons.lang3.StringUtils;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.USER_NAME;

@Slf4j
@Component
@DependsOn("invokerConfig")
public class SmartUvDqInvoker extends BaseDataQueryInvoker<TaggerDataDto, Map<String, Object>> {

    @Override
    public Map<String, String> buildParamToMap(Map<String, Object> params) throws Exception {
        return null;
    }

    @Override
    public String buildParamToJson(Map<String, Object> params) throws Exception {
        return JsonUtils.toJson(params);
    }

    @Override
    public TaggerDataDto parseResult(Map<String, Object> params, String response) throws Exception {
        BaseResult<TaggerDataDto> apiResult = JsonUtils.fromJson(response, JsonUtils.buildParametricType(BaseResult.class, TaggerDataDto.class));
        if (apiResult == null || apiResult.getStatus() != 0) {
            QMonitor.recordOne("get_smart_uv_response_parse_fail");
            return null;
        }
        log.info("getSmartUvResponseParseSuccess, param:{}, result:{}", JsonUtils.toJson(params), JsonUtils.toJson(apiResult));
        return apiResult.getData();
    }


    @Override
    public String getCacheKey(Map<String, Object> params) {
        return String.format("smart_uv_%s", params.get(USER_NAME));
    }

    public TaggerDataDto queryTaggerData(String userName) {
        return StringUtils.isNotBlank(userName) ? query(ImmutableMap.of(IdentityDqInvoker.USER_NAME, userName)) : null;
    }

}
