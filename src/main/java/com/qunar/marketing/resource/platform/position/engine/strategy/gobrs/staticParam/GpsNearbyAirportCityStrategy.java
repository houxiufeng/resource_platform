package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs.staticParam;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.LocationCityDqInvoker;
import com.qunar.marketing.resource.platform.common.model.Cparam;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.service.InfoCenterService;
import com.qunar.marketing.resource.platform.position.service.QZeroCityAirportService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.APP_CODE;

/**
 * 自适应GPS定位城市到附近有机场城市
 */
@Slf4j
@Service
public class GpsNearbyAirportCityStrategy implements StaticStrategy{

    @Resource
    private LocationCityDqInvoker locationCityDqInvoker;
    @Autowired
    private InfoCenterService infoCenterService;
    @Autowired
    private QZeroCityAirportService qZeroCityAirportService;

    @Override
    public boolean checkParam(UserRequestContext userRequestContext, String staticKey, String staticVal) {
        if (StringUtils.isBlank(staticVal)) {
            return false;
        }
        List<String> configCityList = Arrays.stream(staticVal.split(",")).map(x -> x.replace("市", "")).collect(Collectors.toList());
        if (CollectionUtils.isEmpty(configCityList)) {
            return false;
        }
        //经度
        String lgt = userRequestContext.getLgt();
        //维度
        String lat = userRequestContext.getLat();
        if (StringUtils.isBlank(lgt) || StringUtils.isBlank(lat)) {
            Cparam cParam = JsonUtils.fromJson(userRequestContext.getCParam(), Cparam.class);
            if (cParam == null || StringUtils.isBlank(cParam.getLgt()) || StringUtils.isBlank(cParam.getLat())) {
                log.info("GpsNearbyAirportCityStrategy_pre_check_null, cparam:{}", Optional.ofNullable(cParam).map(JsonUtils::toJson).orElse(StringUtils.EMPTY));
                return false;
            }
            lgt = cParam.getLgt();
            lat = cParam.getLat();
        }
        log.info("GpsNearbyAirportCityStrategy, staticKey:{}, staticVal:{}", staticKey, staticVal);
        String cityName = getGPSCityName(lat, lgt);
        cityName = getAirportCityName(cityName);
        //如果推荐的城市有机场，那么是我们想要的城市，否则不是我们想要的城市
        List<String> airPortCodeByCity = infoCenterService.getAirPortCodeByCity(cityName);
        if (CollectionUtils.isEmpty(airPortCodeByCity)) {
            log.info("推荐城市[{}]无机场",cityName);
            return false;
        }
        return configCityList.contains(cityName);
    }

    /**
     * 根据GPS定位城市
     * @param lat
     * @param lgt
     * @return
     */
    private String getGPSCityName(String lat, String lgt) {
        LocationCityDqInvoker.Address location = locationCityDqInvoker.getLocation(Double.parseDouble(lgt), Double.parseDouble(lat), 1, APP_CODE, 1, APP_CODE);
        if (location == null || location.getAddressDetail() == null || StringUtils.isBlank(location.getAddressDetail().getCity())) {
            log.info("GPSCityService_location_city_null");
            QMonitor.recordOne("GPSCityService_location_city_null");
            return StringUtils.EMPTY;
        }
        // 后续的操作中，城市都没有带市字
        return location.getAddressDetail().getCity().replace("市", "");
    }

    /**
     * 找附近有机场的城市
     * @param cityName
     * @return
     */
    private String getAirportCityName(String cityName) {
        List<String> airPortCodeByCity = infoCenterService.getAirPortCodeByCity(cityName);
        if (CollectionUtils.isNotEmpty(airPortCodeByCity)) {
            return cityName;
        }
        return qZeroCityAirportService.getSuggestCityName(cityName);
    }
}
