package com.qunar.marketing.resource.platform.api.invoker;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.position.model.CrossCouponResponse;
import lombok.Builder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Objects;

/**
 * @Author zichengc.li
 * @Date 2024/3/4 12:18
 * @Description 获取用户最大券金额
 */
@Slf4j
@Component
@DependsOn("invokerConfig")
public class CrossCouponDqInvoker extends BaseDataQueryInvoker<CrossCouponResponse.CrossCouponDto, CrossCouponDqInvoker.CrossCouponRequest> {


    @Override
    public Map<String, String> buildParamToMap(CrossCouponRequest params) throws Exception {
        return null;
    }

    @Override
    public String buildParamToJson(CrossCouponRequest params) throws Exception {
        return JsonUtils.toJson(params);
    }

    @Override
    public CrossCouponResponse.CrossCouponDto parseResult(CrossCouponRequest params, String response) throws Exception {
        CrossCouponResponse crossCouponResponse = JsonUtils.fromJson(response, CrossCouponResponse.class);
        if (Objects.isNull(crossCouponResponse) || crossCouponResponse.getCode() != 0 || Objects.isNull(crossCouponResponse.getData())) {
            return null;
        }
        return crossCouponResponse.getData();
    }

    public CrossCouponResponse.CrossCouponDto crossCoupon(String userId, String userName, String scene) {
        // userId过滤
        if (StringUtils.isBlank(userId)) {
            QMonitor.recordOne("cross_coupon_param_error");
            return null;
        }
        CrossCouponDqInvoker.CrossCouponRequest crossCouponRequest = CrossCouponDqInvoker.CrossCouponRequest.builder().userId(userId).userName(userName).scene(scene).build();
        return query(crossCouponRequest);
    }

    @Override
    public String getCacheKey(CrossCouponRequest params) {
        return params.toString();
    }


    @Data
    @Builder
    public static class CrossCouponRequest {
        private String userId;

        private String userName;

        private String scene;
    }

}
