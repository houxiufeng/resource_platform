package com.qunar.marketing.resource.platform.api.invoker;

import com.google.common.collect.Maps;

import com.qunar.market.http.BaseResult;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.model.ActivityPerceptionVO;
import com.qunar.marketing.resource.platform.common.model.AvailableCoupon;

import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import lombok.extern.slf4j.Slf4j;
import qunar.tc.qconfig.client.spring.QMapConfig;

/**
 * 默发券感知和展示券
 * @author leileil.zhang
 */
@Slf4j
@Component
@DependsOn("invokerConfig")
public class DefaultCouponAwareDqInvoker extends BaseDataQueryInvoker<List<AvailableCoupon>, Map<String, String>> {

    public static final String USER_NAME = "userName";

    @QMapConfig(value = "invoker.properties", key = "default_coupon_aware_activityId", defaultValue = "appHomePagePop")
    private static String defaultCouponAwareActivityId;
    @Override
    public Map<String, String> buildParamToMap(Map<String, String> params) throws Exception {
        Map<String, String> requestParamMap = Maps.newHashMap();
        requestParamMap.put("userName", params.get(USER_NAME));
        requestParamMap.put("activityId", defaultCouponAwareActivityId);
        requestParamMap.put("mergeBiz", "true");
        return requestParamMap;
    }

    @Override
    public String buildParamToJson(Map<String, String> params) throws Exception {
        return null;
    }

    @Override
    public List<AvailableCoupon> parseResult(Map<String, String> params, String response) throws Exception {
        BaseResult<ActivityPerceptionVO> apiResult = JsonUtils.fromJson(response, JsonUtils.buildParametricType(BaseResult.class, ActivityPerceptionVO.class));
        if (Objects.isNull(apiResult) || apiResult.getStatus() != 0 || Objects.isNull(apiResult.getData())) {
            return null;
        }
        return apiResult.getData().getSuccess();
    }


    @Override
    public String getCacheKey(Map<String, String> params) {
        String userName = params.get(USER_NAME);
        return String.format("defaultCouponAwareCache_%s_", userName);
    }

    public List<AvailableCoupon> getCoupons(String userName) {
        Map<String, String> map = Maps.newHashMap();
        map.put(USER_NAME, userName);
        return query(map);
    }
}
