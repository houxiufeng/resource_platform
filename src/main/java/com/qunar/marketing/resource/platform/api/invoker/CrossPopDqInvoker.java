package com.qunar.marketing.resource.platform.api.invoker;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.model.param.CrossCommonParam;
import com.qunar.marketing.resource.platform.common.model.resp.CrossPopResp;
import com.qunar.marketing.resource.platform.position.engine.strategy.gobrs.ExternalDependency.CrossCouponService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * 交叉券接口
 * @author xiaokai.lin
 * @date 2025/1/8 17:01
 */
@Slf4j
@Service
@DependsOn("invokerConfig")
public class CrossPopDqInvoker extends BaseDataQueryInvoker<CrossCouponService.ShowData, CrossCommonParam> {

    @Override
    public Map<String, String> buildParamToMap(CrossCommonParam params) throws Exception {
        return null;
    }

    @Override
    public String buildParamToJson(CrossCommonParam params) throws Exception {
        return JsonUtils.toJson(params);
    }

    @Override
    public CrossCouponService.ShowData parseResult(CrossCommonParam params, String response) throws Exception {
        CrossPopResp crossPopResp = JsonUtils.fromJson(response, CrossPopResp.class);
        if (crossPopResp == null || crossPopResp.getCode() != 0 || crossPopResp.getData() == null) {
            log.info("cross_pop_resp_error, un={}, scene={}", params.getUserName(), params.getScene());
            QMonitor.recordOne("cross_pop_resp_error");
            return null;
        }
        return crossPopResp.getData().getShowData();
    }

    @Override
    public String getCacheKey(CrossCommonParam params) {
        return String.format("cp_%s_%s", params.getUserName(), params.getScene());
    }

    public CrossCouponService.ShowData getCrossPop(String userName, String userId, String scene) {
        if (StringUtils.isBlank(userName) || StringUtils.isBlank(userId) || StringUtils.isBlank(scene)) {
            log.info("getCrossPop param missing, userName={}, userId={}, scene={}", userName, userId, scene);
            return null;
        }
        CrossCommonParam param = new CrossCommonParam();
        param.setScene(scene);
        param.setUserId(userId);
        param.setUserName(userName);
        return query(param);
    }
}
