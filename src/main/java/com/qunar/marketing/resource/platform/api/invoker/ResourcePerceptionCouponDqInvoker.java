package com.qunar.marketing.resource.platform.api.invoker;

import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.CheckUtils;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.invoker.CouponInvoker;
import com.qunar.marketing.resource.platform.common.model.CouponData;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Objects;

/**
 * 资源位流程感知查发券
 */
@Slf4j
@Component
@DependsOn("invokerConfig")
public class ResourcePerceptionCouponDqInvoker extends BaseDataQueryInvoker<CouponData, Map<String, String>> {

    private static final String USER_NAME = "userName";
    private static final String ACTIVITY_ID = "activityId";
    private static final String BIZ_TAB = "bizTab";
    private static final String QUERY_TYPE = "queryType";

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
        if (Objects.isNull(couponResponse) || Objects.isNull(couponResponse.getData())) {
            QMonitor.recordOne("query_grant_perception_coupon_reps_null");
            return null;
        }
        QMonitor.recordOne("query_grant_perception_coupon_success");
        log.info("ResourcePerceptionCouponDqInvoker_success, param:{}, result:{}", JsonUtils.toJson(params), JsonUtils.toJson(couponResponse));
        return couponResponse.getData();
    }

    @Override
    public String getCacheKey(Map<String, String> params) {
        return String.format("%s_%s_%s", params.get(USER_NAME), params.get(ACTIVITY_ID), params.get(BIZ_TAB));
    }

    /**
     * 资源位流程感知查发券
     *
     * @param userName   用户名
     * @param activityId 活动id（bizTabPop：业务线tab页弹窗、homePageBanner：首页楼层腰卡...）
     * @param bizTab     业务线tab标识符
     * @param cParam     C参
     * @return
     */
    public CouponData queryGrantPerceptionCoupon(String userName, String activityId, String bizTab, String cParam, String queryType) {
        if (CheckUtils.checkEmpty(userName, activityId)) {
            QMonitor.recordOne("query_grant_perception_coupon_req_empty");
            return null;
        }
        Map<String, String> param = Maps.newHashMap();
        param.put(USER_NAME, userName);
        param.put(ACTIVITY_ID, activityId);
        param.put(BIZ_TAB, StringUtils.isBlank(bizTab) ? StringUtils.EMPTY : bizTab.toLowerCase());
        if (StringUtils.isNotEmpty(cParam)) {
            param.put("cParam", cParam);
        }
        param.put(QUERY_TYPE, queryType);
        return query(param);
    }
}
