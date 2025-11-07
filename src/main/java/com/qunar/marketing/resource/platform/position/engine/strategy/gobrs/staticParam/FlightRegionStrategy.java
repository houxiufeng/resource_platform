package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs.staticParam;

import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.enums.AppletBizEnum;
import com.qunar.marketing.resource.platform.position.service.InfoCenterService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Arrays;

@Slf4j
@Service
public class FlightRegionStrategy implements StaticStrategy{

    @Autowired
    private InfoCenterService infoCenterService;
    private static final String DOMESTIC = "domestic";
    private static final String INTERNATIONAL = "international";

    @Override
    public boolean checkParam(UserRequestContext userRequestContext, String staticKey, String staticVal) {
        boolean isInterAirLine = infoCenterService.isInterAirLine(userRequestContext.getDeparture(), userRequestContext.getArrival());
        if (INTERNATIONAL.equals(staticVal)) {
            return isInterAirLine;
        }
        if (DOMESTIC.equals(staticVal)) {
            return !isInterAirLine;
        }
        return false;
    }
}
