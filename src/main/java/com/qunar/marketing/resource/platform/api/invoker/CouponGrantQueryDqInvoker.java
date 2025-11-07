package com.qunar.marketing.resource.platform.api.invoker;

import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.enums.CouponChannelEnum;
import com.qunar.marketing.resource.platform.common.enums.CouponTerminalEnum;
import com.qunar.marketing.resource.platform.common.invoker.CouponInvoker;
import com.qunar.marketing.resource.platform.common.model.CouponData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Map;

/**
 * 落地页查发券接口
 */
@Slf4j
@Component
@DependsOn("invokerConfig")
public class CouponGrantQueryDqInvoker extends BaseDataQueryInvoker<CouponData, Map<String, String>> {

    private static final String USER_NAME = "userName";
    private static final String IDENTITY = "identity";
    private static final String TERMINAL = "terminal";
    private static final String CHANNEL = "channel";

    @Resource
    private CouponInvoker couponInvoker;

    @Override
    public Map<String, String> buildParamToMap(Map<String, String> params) throws Exception {
        return params;
    }

    @Override
    public String buildParamToJson(Map<String, String> params) throws Exception {
        return null;
    }

    @Override
    public CouponData parseResult(Map<String, String> params, String response) throws Exception {
        CouponInvoker.CouponResponse couponResponse = JsonUtils.fromJson(response, CouponInvoker.CouponResponse.class);
        if (couponResponse == null || couponResponse.getStatus() != 0 || couponResponse.getData() == null) {
            QMonitor.recordOne("grant_query_coupon_empty");
            return null;
        }
        return couponResponse.getData();
    }

    @Override
    public String getCacheKey(Map<String, String> params) {
        return String.format("%s_%s_%s_%s", params.get(USER_NAME), params.get(IDENTITY), params.get(TERMINAL), params.get(CHANNEL));
    }

    public CouponData grantQueryCoupon(String userName, String identityEnum, CouponTerminalEnum couponTerminalEnum, CouponChannelEnum couponChannelEnum) {
        Map<String, String> param = Maps.newHashMap();
        param.put(USER_NAME, userName);
        param.put(IDENTITY, identityEnum);
        param.put(TERMINAL, couponTerminalEnum.name());
        param.put(CHANNEL, couponChannelEnum.name());
        return query(param);
    }
}
