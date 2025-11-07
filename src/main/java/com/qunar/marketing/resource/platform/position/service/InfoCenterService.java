package com.qunar.marketing.resource.platform.position.service;

import com.qunar.flight.qmonitor.QMonitor;
import com.travelco.rdf.infocenter.InfoCenter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Slf4j
public class InfoCenterService {

    public static final String CHINA = "China";

    /**
     * 出发地或者目的地有一个是国际城市，那么就是国际航班
     * @param depCity
     * @param arrCity
     * @return
     */
    public boolean isInterAirLine(String depCity, String arrCity) {
        return isInter(depCity) || isInter(arrCity);
    }

    public boolean isInter(String cityName) {
        if (StringUtils.isBlank(cityName)) {
            log.info("InfoCenterService.isInter_cityName_blank");
            return false;
        }
        String countryName = InfoCenter.getCountryFromCity(cityName, "en");
        if (!CHINA.equals(countryName)) {
            return true;
        }
        return false;
    }

    public List<String> getAirPortCodeByCity(String city) {
        if (StringUtils.isBlank(city)) {
            return null;
        }
        try {
            return InfoCenter.getAirportCodelistFromCity(city);
        } catch (Exception e) {
            QMonitor.recordOne("helpRun_infocenter_error");
            log.error("getAirPortCodeByCity error, city={}", city, e);
        }
        return null;
    }


}
