package com.qunar.marketing.resource.platform.api.invoker;

import com.google.common.collect.Maps;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.invoker.CouponInvoker;
import com.qunar.marketing.resource.platform.common.model.AvailableCoupon;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.APP_CODE;
import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.USER_NAME;

/**
 * thor 内部业务系统发券
 */
@Slf4j
@Component
@DependsOn("invokerConfig")
public class ThorCouponGrantDqInvoker extends BaseDataQueryInvoker<List<AvailableCoupon>, Map<String, String>> {

    private static final String GIFT_ID = "giftId";

    @Override
    public Map<String, String> buildParamToMap(Map<String, String> params) throws Exception {
        return params;
    }

    @Override
    public String buildParamToJson(Map<String, String> params) throws Exception {
        return null;
    }

    @Override
    public List<AvailableCoupon> parseResult(Map<String, String> params, String response) throws Exception {
        CouponInvoker.CouponResponse couponResponse = JsonUtils.fromJson(response, CouponInvoker.CouponResponse.class);
        if (couponResponse == null || couponResponse.getStatus() != 0 || couponResponse.getData() == null || CollectionUtils.isEmpty(couponResponse.getData().getSuccess())) {
            log.info("CouponInvoker.CouponResponse={}, params={}", Optional.ofNullable(couponResponse).map(JsonUtils::toJson).orElse(""), JsonUtils.toJson(params));
            return null;
        }
        return couponResponse.getData().getSuccess();
    }

    @Override
    public String getCacheKey(Map<String, String> params) {
        return String.format("%s_%s", params.get(USER_NAME), params.get(GIFT_ID));
    }

    public List<AvailableCoupon> couponAcquire(String userName, String giftId) {
        if (StringUtils.isEmpty(giftId)) {
            return null;
        }
        Map<String, String> paramMap = Maps.newHashMap();
        paramMap.put(USER_NAME, userName);
        paramMap.put(GIFT_ID, giftId);
        paramMap.put("appCode", APP_CODE);
        return query(paramMap);
    }
}
