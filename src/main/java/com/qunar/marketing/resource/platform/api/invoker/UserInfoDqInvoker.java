package com.qunar.marketing.resource.platform.api.invoker;

import com.google.common.collect.Maps;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.config.ResourcePropertyConfig;
import com.qunar.marketing.resource.platform.common.model.FinancialRealNameResponse;
import com.qunar.marketing.resource.platform.common.model.RealNameVo;
import com.qunar.pay.external.QunarPayHelper;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QMapConfig;

import java.util.Map;

@Slf4j
@Component
@DependsOn("invokerConfig")
public class UserInfoDqInvoker extends BaseDataQueryInvoker<RealNameVo, Map<String, String>> {

    private static final String USER_ID = "userId";
    @QMapConfig(value = "invoker.properties", key = "financialAresSignKey", defaultValue = "21D215F028799F2893CFEBB4230CD7F5")
    private static String financialAresSignKey;

    @Override
    public Map<String, String> buildParamToMap(Map<String, String> params) throws Exception {
        return params;
    }

    @Override
    public String buildParamToJson(Map<String, String> params) throws Exception {
        return null;
    }

    @Override
    public RealNameVo parseResult(Map<String, String> params, String response) throws Exception {
        FinancialRealNameResponse financialRealNameResponse = JsonUtils.fromJson(response, FinancialRealNameResponse.class);
        if (financialRealNameResponse == null || financialRealNameResponse.hasError() || financialRealNameResponse.getData() == null) {
            return null;
        }
        log.info("UserInfoInvoker_success, param:{}, result:{}", JsonUtils.toJson(params), JsonUtils.toJson(financialRealNameResponse));
        return financialRealNameResponse.getData();
    }


    @Override
    public String getCacheKey(Map<String, String> params) {
        return params.get(USER_ID);
    }

    public RealNameVo queryUserRealNameInfo(String userId) {
        if (StringUtils.isBlank(userId)) {
            return null;
        }
        Map<String, String> param = Maps.newHashMap();
        param.put("userId", userId);
        param.put("version", ResourcePropertyConfig.getFinancialAresVersion());
        param.put("busiTypeId", ResourcePropertyConfig.getFinancialAresBusiTypeId());
        param.put("merchantCode", ResourcePropertyConfig.getFinancialAresMerchantCode());
        param.put("HMAC", createHmac(param));
        return query(param);
    }

    private static String createHmac(Map<String, String> params) {
        return QunarPayHelper.sign(params, financialAresSignKey, "MD5");
    }
}
