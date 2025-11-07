package com.qunar.marketing.resource.platform.common.invoker;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.flight.userproduct.api.commonhome.CommonHomeInformationFlowService;
import com.qunar.flight.userproduct.vo.request.BizCommonVO;
import com.qunar.flight.userproduct.vo.request.CommonHomeInformationFlowRequest;
import com.qunar.flight.userproduct.vo.response.CommonHomeInformationFlowLowPriceResponse;
import com.qunar.flight.userproduct.vo.response.CommonHomeLowPriceRecommendFlightInfo;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.LowPriceFlightDqInvoker;
import com.qunar.marketing.resource.platform.common.model.Cparam;
import com.qunar.marketing.resource.platform.common.model.resp.LowPriceFlightResp;
import lombok.Builder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;

/**
 * @Author huihui.yan
 * @Date 2024/3/16
 * @Description
 */
@Slf4j
@Service
public class FlightLowPriceQueryInvoker {

    @Resource
    private LowPriceFlightDqInvoker lowPriceFlightDqInvoker;

    @QMapConfig(value = "resource.properties", key = "lowPriceFlightDqSwitch", defaultValue = "false")
    private static boolean lowPriceFlightDqSwitch;

    @DubboReference(version = "1.0.0", registry = "urban", id = "commonHomeInformationFlowService", check = false, timeout = 500, cluster = "failfast")
    private CommonHomeInformationFlowService commonHomeInformationFlowService;

    /**
     * 根据用户名，查询一段时间内的订单
     */
    public FlightLowPrice getFlightMoney(String userName, Cparam cparam, String arrCityName, String depCityName) {
        if (!lowPriceFlightDqSwitch) {
            return getFlightMoneyDubbo(userName, cparam, arrCityName, depCityName);
        }
        LowPriceFlightResp.FlightInfo lowPriceFlight = lowPriceFlightDqInvoker.getLowPriceFlight(cparam, userName, depCityName, arrCityName);
        if (lowPriceFlight == null || lowPriceFlight.getPrice() <= 0) {
            return null;
        }
        String discount = lowPriceFlight.getDiscount();
        if (StringUtils.isBlank(discount)) {
            return FlightLowPrice.builder().money(lowPriceFlight.getPrice()).build();
        }
        return FlightLowPrice.builder().money(lowPriceFlight.getPrice()).discount(discount).build();
    }

    public FlightLowPrice getFlightMoneyDubbo(String userName, Cparam cparam, String arrCityName, String depCityName) {
        CommonHomeInformationFlowLowPriceResponse lowPrice = null;
        BizCommonVO bizCommonVO = new BizCommonVO();
        if (cparam != null) {
            BeanUtils.copyProperties(cparam, bizCommonVO);
        }

        long start = System.currentTimeMillis();
        try {
            bizCommonVO.setUn(userName);
            CommonHomeInformationFlowRequest commonHomeInformationFlowRequest = new CommonHomeInformationFlowRequest();
            commonHomeInformationFlowRequest.setArrCityName(arrCityName);
            commonHomeInformationFlowRequest.setDepCityName(depCityName);
            lowPrice = commonHomeInformationFlowService.getLowPrice(bizCommonVO, commonHomeInformationFlowRequest);
            log.info("用户:{},getFlightMoney bizCommonVO:{},commonHomeInformationFlowRequest:{},result:{}", userName, JsonUtils.toJson(bizCommonVO), JsonUtils.toJson(commonHomeInformationFlowRequest), JsonUtils.toJson(lowPrice));
        } catch (Exception e) {
            QMonitor.recordOne("flight_low_price_query_error");
            log.error("flight_low_price_query_error username:{},arrCityName:{},depCityName:{}", userName, arrCityName, depCityName, e);
        } finally {
            QMonitor.recordQuantile("commonHomeInformationFlowService_getLowPrice_latency", System.currentTimeMillis() - start);
        }

        if (lowPrice == null) {
            return null;
        }
        CommonHomeLowPriceRecommendFlightInfo flightInfo = lowPrice.getFlightInfo();
        if (flightInfo == null || flightInfo.getPrice() <= 0) {
            return null;
        }
        String discount = flightInfo.getDiscount();
        if (StringUtils.isBlank(discount)) {
            return FlightLowPrice.builder().money(flightInfo.getPrice()).build();
        }
        return FlightLowPrice.builder().money(flightInfo.getPrice()).discount(discount).build();
    }

    @Data
    @Builder
    public static class FlightLowPrice {
        private int money;
        private String discount;
    }
}
