package com.qunar.marketing.resource.platform.api.invoker;

import com.google.common.collect.Maps;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.model.ApiResponse;
import com.qunar.marketing.resource.platform.common.model.Cparam;
import com.qunar.marketing.resource.platform.common.model.FinancialCardPopVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
@DependsOn("invokerConfig")
public class QunarFloatRemindDqInvoker extends BaseDataQueryInvoker<FinancialCardPopVo, Map<String, Object>> {


    public static final String CPARAM = "cParam";

    @Override
    public Map<String, String> buildParamToMap(Map<String, Object> params) throws Exception {
        return null;
    }

    @Override
    public String buildParamToJson(Map<String, Object> params) throws Exception {
        return JsonUtils.toJson(params);
    }

    @Override
    public FinancialCardPopVo parseResult(Map<String, Object> params, String response) throws Exception {
        ApiResponse<FinancialCardPopVo> financialCardPopResponse = JsonUtils.fromJson(response, JsonUtils.buildParametricType(ApiResponse.class, FinancialCardPopVo.class));
        if (financialCardPopResponse == null || financialCardPopResponse.getCode() != 200) {
            return null;
        }
        log.info("QunarFloatRemindInvoker_success, param:{}, result:{}", JsonUtils.toJson(params), JsonUtils.toJson(financialCardPopResponse));
        return financialCardPopResponse.getData();
    }


    @Override
    public String getCacheKey(Map<String, Object> params) {
        Cparam cparam = (Cparam)params.get(CPARAM);
        return String.format("%s_%s_%s", cparam.getUid(), cparam.getUn(), cparam.getCqp());
    }

    public FinancialCardPopVo queryFinancialCardFloat(Cparam cparam) {
        Map<String, Object> param = Maps.newHashMap();
        param.put(CPARAM, cparam);
        return query(param);
    }
}
