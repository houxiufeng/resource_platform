package com.qunar.marketing.resource.platform.api.invoker;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.model.Cparam;
import com.qunar.marketing.resource.platform.common.model.param.LowPriceFlightParam;
import com.qunar.marketing.resource.platform.common.model.resp.LowPriceFlightResp;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * 机票低价接口
 * @author xiaokai.lin
 * @date 2025/1/7 21:42
 */
@Slf4j
@Service
@DependsOn("invokerConfig")
public class LowPriceFlightDqInvoker extends BaseDataQueryInvoker<LowPriceFlightResp.FlightInfo, LowPriceFlightParam> {

    @Override
    public Map<String, String> buildParamToMap(LowPriceFlightParam params) throws Exception {
        return null;
    }

    @Override
    public String buildParamToJson(LowPriceFlightParam params) throws Exception {
        return JsonUtils.toJson(params);
    }

    @Override
    public LowPriceFlightResp.FlightInfo parseResult(LowPriceFlightParam params, String response) throws Exception {
        LowPriceFlightResp lowPriceFlightResp = JsonUtils.fromJson(response, LowPriceFlightResp.class);
        if (lowPriceFlightResp == null || lowPriceFlightResp.getBsStatus() != 0) {
            log.info("low_price_flight_resp_error, params={}", JsonUtils.toJson(params));
            QMonitor.recordOne("low_price_flight_resp_error");
            return null;
        }
        return lowPriceFlightResp.getFlightInfo();
    }

    @Override
    public String getCacheKey(LowPriceFlightParam params) {
        return String.format("lpf_%s_%s_%s", params.getUn(), params.getDepCityName(), params.getArrCityName());
    }

    public LowPriceFlightResp.FlightInfo getLowPriceFlight(Cparam cparam, String userName, String depCityName, String arrCityName) {
        if (StringUtils.isBlank(userName) || StringUtils.isBlank(depCityName) || StringUtils.isBlank(arrCityName)) {
            return null;
        }
        LowPriceFlightParam param = new LowPriceFlightParam();
        BeanUtils.copyProperties(cparam, param);
        param.setUn(userName);
        param.setDepCityName(depCityName);
        param.setArrCityName(arrCityName);
        return query(param);
    }
}
