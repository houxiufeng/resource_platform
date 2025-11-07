package com.qunar.marketing.resource.platform.api.invoker;

import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.config.ResourcePropertyConfig;
import com.qunar.marketing.resource.platform.common.model.CouponAmountParam;
import com.qunar.marketing.resource.platform.position.model.dto.CouponAmountV2Response;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 *
 */
@Slf4j
@Component
@DependsOn("invokerConfig")
public class CouponAmountDqV2Invoker extends BaseDataQueryInvoker<List<CouponAmountV2Response.CouponList>, CouponAmountParam> {

    private static final String REAL_COUPON_VALUE = "RealCouponValue_Desc";

    private static final String COUPONS_FOR_USER_ID = "couponsForUserId";

    @Override
    public Map<String, String> buildParamToMap(CouponAmountParam params) throws Exception {
        Map<String, String> requestParamMap = Maps.newHashMap();
        requestParamMap.put("userId", params.getUserId());
        requestParamMap.put("couponfrom", "homePageCardOne");
        requestParamMap.put("biz", params.getBiz());
        requestParamMap.put("t", COUPONS_FOR_USER_ID);
        requestParamMap.put("sortingType", REAL_COUPON_VALUE);
        requestParamMap.put("limit", String.valueOf(params.getLimitCnt()));
        requestParamMap.put("realCouponValueLower", String.valueOf(params.getMinAmount()));
        requestParamMap.put("realCouponValueUpper", String.valueOf(params.getMaxAmount()));
        return requestParamMap;
    }

    @Override
    public String buildParamToJson(CouponAmountParam params) throws Exception {
        return null;
    }

    @Override
    public List<CouponAmountV2Response.CouponList> parseResult(CouponAmountParam couponAmountParam, String response) throws Exception {
        CouponAmountV2Response couponAmountResponse = JsonUtils.fromJson(response, CouponAmountV2Response.class);
        if (Objects.isNull(couponAmountResponse) || Objects.isNull(couponAmountResponse.getData())) {
            log.info("get_v2_coupon_max_amount_response_parse_fail, userId={}, biz={}, response={}", couponAmountParam.getUserId(), couponAmountParam.getBiz(), response);
            QMonitor.recordOne("get_v2_coupon_max_amount_response_parse_fail");
            return null;
        }

        return couponAmountResponse.getData().getCouponList();
    }


    @Override
    public String getCacheKey(CouponAmountParam params) {
        return params.toString();
    }

    public Integer getMaxCouponAmount(String userId, String biz, Integer minAmount, Integer maxAmount) {
        // 获取用户所拥有的券
        String bizParam = ResourcePropertyConfig.getBizMap().get(biz);
        // userId过滤
        if (StringUtils.isEmpty(userId) || StringUtils.isEmpty(bizParam)) {
            QMonitor.recordOne("get_v2_coupon_max_amount_user_id_biz_empty");
            return null;
        }
        List<CouponAmountV2Response.CouponList> couponList = query(new CouponAmountParam(userId, bizParam, minAmount, maxAmount, 1));
        if (CollectionUtils.isEmpty(couponList)) {
            log.info("get_v2_max_coupon_amount_empty, userId={}, biz={}", userId, biz);
            QMonitor.recordOne("get_v2_max_coupon_amount_empty");
            return null;
        }

        // 判断入参biz和出参biz是否一致
        if (!ResourcePropertyConfig.getBizMap().get(biz).equals(couponList.get(0).getBiz())) {
            log.info("get_v2_max_coupon_amount_biz_different, userId={}, biz={}, rspBiz={}", userId, biz, couponList.get(0).getBiz());
            QMonitor.recordOne("get_v2_max_coupon_amount_biz_different");
            return null;
        }

        // 类型转换：将String转换为BigDecimal
        BigDecimal amount = new BigDecimal(couponList.get(0).getRealCouponValue());

        // 向下取整
        return amount.setScale(0, RoundingMode.FLOOR).intValueExact();
    }
}
