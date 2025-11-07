package com.qunar.marketing.resource.platform.position.service.ingest;

import com.qunar.marketing.resource.platform.common.model.FinancialCardPopVo;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.model.RemoteServiceInfo;
import com.qunar.marketing.resource.platform.position.model.popup.ImageLottiePopVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class FinancialCardPopIngestor implements Ingestor<ImageLottiePopVo, FinancialCardPopVo>{
    @Override
    public ImageLottiePopVo ingestData(FinancialCardPopVo data, String destination, PositionStrategyContext strategyContext, RemoteServiceInfo remoteServiceInfo) {
        if (data == null) {
            return null;
        }
        ImageLottiePopVo imageLottiePopVo = new ImageLottiePopVo();
        imageLottiePopVo.setPopType(1);
        imageLottiePopVo.setImageUrl(data.getImageUrl());
        imageLottiePopVo.setJumpUrl(data.getJumpUrl());
        imageLottiePopVo.setImageWidth(data.getImageWidth());
        imageLottiePopVo.setImageHeight(data.getImageHeight());
        imageLottiePopVo.setActivityId(data.getActivityId());
        imageLottiePopVo.setBusinessType(data.getBusinessType());
        return imageLottiePopVo;
    }
}
