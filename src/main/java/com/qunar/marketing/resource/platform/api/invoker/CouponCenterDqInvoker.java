package com.qunar.marketing.resource.platform.api.invoker;

import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.http.BaseResult;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.model.AppletBizCouponInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 *
 */
@Slf4j
@Component
@DependsOn("invokerConfig")
public class CouponCenterDqInvoker extends BaseDataQueryInvoker<AppletBizCouponInfo, Map<String, String>> {

    private static final String USER_ID = "userId";
    public static final String BIZ = "biz";

    @Override
    public Map<String, String> buildParamToMap(Map<String, String> params) throws Exception {
        return null;
    }

    @Override
    public String buildParamToJson(Map<String, String> params) throws Exception {
        // 构建请求参数
        HashMap<String, String> param = Maps.newHashMap();
        param.put("biz", params.get(BIZ));
        param.put("userId", params.get(USER_ID));
        param.put("bd_source", "wx");
        param.put("platform", "wechat");
        return JsonUtils.toJson(param);
    }

    @Override
    public AppletBizCouponInfo parseResult(Map<String, String> params, String response) throws Exception {
        BaseResult<AppletBizCouponInfo> result = JsonUtils.fromJson(response, JsonUtils.buildParametricType(BaseResult.class, AppletBizCouponInfo.class));
        if (result == null || result.getStatus() != 0) {
            log.error("get_applet_coupon_by_biz_parse_error, userId:{}", params.get(USER_ID));
            QMonitor.recordOne("get_applet_coupon_by_biz_parse_error");
            return null;
        }
        // 判断接口返回值
        AppletBizCouponInfo data = result.getData();
        if (data == null || CollectionUtils.isEmpty(data.getTab()) || CollectionUtils.isEmpty(data.getCouponList())) {
            log.info("get_applet_coupon_by_biz_is_null, userId:{}", params.get(USER_ID));
            QMonitor.recordOne("get_applet_coupon_by_biz_is_null");
            return null;
        }
        return data;
    }

    @Override
    public String getCacheKey(Map<String, String> params) {
        return params.get(BIZ)+"_"+params.get(USER_ID);
    }

    public AppletBizCouponInfo getAppletCouponByBiz(String biz, String userId) {
        Map<String, String> params = Maps.newHashMap();
        params.put(BIZ, biz);
        params.put(USER_ID, userId);
        return query(params);
    }

}
