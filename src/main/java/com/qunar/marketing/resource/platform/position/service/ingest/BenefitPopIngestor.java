package com.qunar.marketing.resource.platform.position.service.ingest;

import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.model.RemoteServiceInfo;
import com.qunar.marketing.resource.platform.position.model.popup.HotelBenefitPopupVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import qunar.ucenter.homefront.hotelflow.api.BenefitPopup;

import static com.qunar.marketing.resource.platform.position.service.mypopup.HotelDataService.*;

@Service
@Slf4j
public class BenefitPopIngestor implements Ingestor<HotelBenefitPopupVo, BenefitPopup>{
    @Override
    public HotelBenefitPopupVo ingestData(BenefitPopup benefitPopup, String destination, PositionStrategyContext strategyContext, RemoteServiceInfo remoteServiceInfo) {

        if (benefitPopup.getShowType() == 3) {
            return getPopType3(benefitPopup);
        }
        if (benefitPopup.getShowType() == 16) {
            return getPopType16(benefitPopup);
        }
        return null;
    }

    private HotelBenefitPopupVo getPopType3(BenefitPopup benefitPopup) {
        HotelBenefitPopupVo hotelBenefitPopupVo = new HotelBenefitPopupVo();
        hotelBenefitPopupVo.setBanner(benefitPopup.getBanner());
        hotelBenefitPopupVo.setBenefitModule(benefitPopup.getBenefitModule());
        hotelBenefitPopupVo.setPopType(3);
        hotelBenefitPopupVo.setActivityId(ACTIVITY_ID);
        hotelBenefitPopupVo.setBusinessType(BUSINESS_TYPE);
        return hotelBenefitPopupVo;
    }

    private HotelBenefitPopupVo getPopType16(BenefitPopup benefitPopup) {
        HotelBenefitPopupVo hotelBenefitPopupVo = new HotelBenefitPopupVo();
        hotelBenefitPopupVo.setPopType(16);
        hotelBenefitPopupVo.setSingleBanner(benefitPopup.getSingleLottieShow());
        hotelBenefitPopupVo.setActivityId(ACTIVITY_ID_NEW);
        hotelBenefitPopupVo.setBusinessType(BUSINESS_TYPE);
        return hotelBenefitPopupVo;
    }

}
