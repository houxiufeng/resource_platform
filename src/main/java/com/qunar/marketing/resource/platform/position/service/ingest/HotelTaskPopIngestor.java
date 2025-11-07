package com.qunar.marketing.resource.platform.position.service.ingest;

import com.google.common.base.Throwables;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.model.Cparam;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.model.RemoteServiceInfo;
import com.qunar.marketing.resource.platform.position.model.popup.HotelTaskPopVo;
import com.qunar.mobile.mpub.utils.SchemeUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;

import static com.qunar.marketing.resource.platform.common.util.CommonUtils.checkNotBlank;

@Service
@Slf4j
public class HotelTaskPopIngestor implements Ingestor<HotelTaskPopVo, Map<String, String>>{
    @Override
    public HotelTaskPopVo ingestData(Map<String, String> data, String destination, PositionStrategyContext strategyContext, RemoteServiceInfo remoteServiceInfo) {

        HotelTaskPopVo hotelTaskPopVo = new HotelTaskPopVo();
        hotelTaskPopVo.setIconUrl(checkNotBlank(data.get("iconUrl"), "iconUrl字段为空"));
        hotelTaskPopVo.setDay(Integer.parseInt(checkNotBlank(data.get("remainDay"), "remainDay字段为空")));
        hotelTaskPopVo.setMoney(new BigDecimal(checkNotBlank(data.get("money"), "money字段为空")));
        hotelTaskPopVo.setPopType(11);
        hotelTaskPopVo.setImageUrl(checkNotBlank(data.get("imgURL"), "imgURL字段为空"));
        hotelTaskPopVo.setJumpUrl(checkNotBlank(data.get("url"), "jumpUrl字段为空"));
        try {
            Cparam cparam = JsonUtils.fromJson(strategyContext.getUserRequestContext().getCParam(), Cparam.class);
            hotelTaskPopVo.setJumpUrl(SchemeUtil.getSchemeProtocol(cparam.getVid(), cparam.getPid()) + checkNotBlank(data.get("url"), "jumpUrl字段为空"));
        } catch (Exception e) {
            QMonitor.recordOne("getSchemeProtocol_error");
            throw Throwables.propagate(e);
        }

        return hotelTaskPopVo;
    }
}
