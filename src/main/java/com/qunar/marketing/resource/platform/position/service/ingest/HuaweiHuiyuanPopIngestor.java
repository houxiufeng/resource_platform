package com.qunar.marketing.resource.platform.position.service.ingest;

import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.model.RemoteServiceInfo;
import com.qunar.marketing.resource.platform.position.model.popup.BasePopInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@Slf4j
public class HuaweiHuiyuanPopIngestor implements Ingestor<BasePopInfo, Map<String, String>>{
    @Override
    public BasePopInfo ingestData(Map<String, String> data, String destination, PositionStrategyContext strategyContext, RemoteServiceInfo remoteServiceInfo) {
        BasePopInfo hotelTaskPopVo = new BasePopInfo();
        hotelTaskPopVo.setPopType(1);
        hotelTaskPopVo.setImageUrl(data.get("imgURL"));
        hotelTaskPopVo.setJumpUrl(data.get("url"));
        hotelTaskPopVo.setActivityId("mine_page_pop_huaawei_huiyuan");
        hotelTaskPopVo.setBusinessType("mine_page_pop");
        return hotelTaskPopVo;
    }
}
