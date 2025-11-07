package com.qunar.marketing.resource.platform.api.invoker;

import com.google.common.collect.Maps;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.model.ApiResponse;
import com.qunar.marketing.resource.platform.common.model.ShakePopupVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
@DependsOn("invokerConfig")
public class MessageRecognitionDqInvoker extends BaseDataQueryInvoker<ShakePopupVo, Map<String, String>> {

    private static final String SCENES = "scenes";
    private static final String SCENES_TYPE = "scenesType";
    private static final String SCENES_DATA = "scenesData";


    @Override
    public Map<String, String> buildParamToMap(Map<String, String> params) throws Exception {
        return null;
    }

    @Override
    public String buildParamToJson(Map<String, String> params) throws Exception {
        return JsonUtils.toJson(params);
    }

    @Override
    public ShakePopupVo parseResult(Map<String, String> params, String response) throws Exception {
        ApiResponse<ShakePopupVo> apiResponse = JsonUtils.fromJson(response, JsonUtils.buildParametricType(ApiResponse.class, ShakePopupVo.class));
        if (apiResponse == null || apiResponse.getCode() != 0 || apiResponse.getData() == null) {
            return null;
        }
        log.info("MessageRecognitionInvoker_success, param:{}, result:{}", JsonUtils.toJson(params), JsonUtils.toJson(apiResponse));
        return apiResponse.getData();
    }


    @Override
    public String getCacheKey(Map<String, String> params) {
        return String.format("%s_%s_%s", params.get(SCENES), params.get(SCENES_TYPE), params.get(SCENES_DATA));
    }

    public ShakePopupVo queryShakePopupData(String scenes, String scenesType, String scenesData) {
        Map<String, String> param = Maps.newHashMap();
        param.put(SCENES, scenes);
        param.put(SCENES_TYPE, scenesType);
        param.put(SCENES_DATA, scenesData);
        return query(param);
    }
}
