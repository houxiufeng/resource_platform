package com.qunar.marketing.resource.platform.api.invoker;

import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.config.ResourcePropertyConfig;
import com.qunar.marketing.resource.platform.position.model.dto.CouponAmountResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Objects;

/**
 *
 */
@Slf4j
@Component
@DependsOn("invokerConfig")
public class CouponAmountDqInvoker extends BaseDataQueryInvoker<CouponAmountResponse.CouponMaxAmount, Map<String, String>> {

    private static final String MARKET = "market";
    private static final String QUERY_BY = "couponMaxValueForUserId";
    public static final String USER_ID = "userId";
    public static final String BIZ = "biz";


    @Override
    public Map<String, String> buildParamToMap(Map<String, String> params) throws Exception {
        Map<String, String> requestParamMap = Maps.newHashMap();
        requestParamMap.put("biz", params.get(BIZ));
        requestParamMap.put("userId", params.get(USER_ID));
        requestParamMap.put("t", QUERY_BY);
        requestParamMap.put("couponfrom", MARKET);
        return requestParamMap;
    }

    @Override
    public String buildParamToJson(Map<String, String> params) throws Exception {
        return null;
    }

    @Override
    public CouponAmountResponse.CouponMaxAmount parseResult(Map<String, String> params, String response) throws Exception {
        CouponAmountResponse couponAmountResponse = JsonUtils.fromJson(response, CouponAmountResponse.class);
        if (Objects.isNull(couponAmountResponse) || couponAmountResponse.getCode() != 200 || Objects.isNull(couponAmountResponse.getData())) {
            log.info("get_coupon_max_amount_response_parse_fail, userId={}, biz={}, response={}", params.get(USER_ID), params.get(BIZ), response);
            return null;
        }

        return couponAmountResponse.getData();
    }


    @Override
    public String getCacheKey(Map<String, String> params) {
        return params.get(BIZ) + "_" + params.get(USER_ID);
    }

    public CouponAmountResponse.CouponMaxAmount getMaxCouponAmount(String userId, String biz) {
        String bizParam = ResourcePropertyConfig.getBizMap().get(biz);
        if (StringUtils.isEmpty(userId) || StringUtils.isEmpty(bizParam)) {
            QMonitor.recordOne("get_coupon_max_amount_user_id_biz_empty");
            return null;
        }

        Map<String, String> map = Maps.newHashMap();
        map.put(BIZ, bizParam);
        map.put(USER_ID, userId);
        return query(map);
    }
}
