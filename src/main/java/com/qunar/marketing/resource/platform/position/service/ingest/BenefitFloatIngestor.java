package com.qunar.marketing.resource.platform.position.service.ingest;

import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.model.RemoteServiceInfo;
import com.qunar.marketing.resource.platform.position.model.popup.ImageLottiePopVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import qunar.ucenter.homefront.hotelflow.api.BenefitPopup;
import qunar.ucenter.homefront.hotelflow.api.HotelBenefitBanner;

import static com.qunar.marketing.resource.platform.position.service.mypopup.HotelDataService.ACTIVITY_ID;
import static com.qunar.marketing.resource.platform.position.service.mypopup.HotelDataService.BUSINESS_TYPE;

@Service
@Slf4j
public class BenefitFloatIngestor implements Ingestor<ImageLottiePopVo, BenefitPopup>{
    @Override
    public ImageLottiePopVo ingestData(BenefitPopup benefitPopup, String destination, PositionStrategyContext strategyContext, RemoteServiceInfo remoteServiceInfo) {

        HotelBenefitBanner banner = benefitPopup.getBanner();
        if (banner == null) {
            return null;
        }
        ImageLottiePopVo imageLottiePopVo = new ImageLottiePopVo();
        imageLottiePopVo.setFloatType(2);
        imageLottiePopVo.setImageWidth(Integer.parseInt(banner.getFloatLayerLottieW()));
        imageLottiePopVo.setImageHeight(Integer.parseInt(banner.getFloatLayerLottieH()));
        imageLottiePopVo.setLottieZip(banner.getFloatLayerLottieZip());
        imageLottiePopVo.setJumpUrl(banner.getFloatLayerJumpUrl());
        imageLottiePopVo.setActivityId(ACTIVITY_ID);
        imageLottiePopVo.setBusinessType(BUSINESS_TYPE);
        return imageLottiePopVo;
    }
}
