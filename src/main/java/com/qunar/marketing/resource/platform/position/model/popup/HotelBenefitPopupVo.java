package com.qunar.marketing.resource.platform.position.model.popup;

import lombok.Data;
import qunar.ucenter.homefront.hotelflow.api.BenefitModule;
import qunar.ucenter.homefront.hotelflow.api.HotelBenefitBanner;
import qunar.ucenter.homefront.hotelflow.api.SingleLottieShow;

@Data
public class HotelBenefitPopupVo extends BasePopInfo{

    private HotelBenefitBanner banner;
    private BenefitModule benefitModule;
    private SingleLottieShow singleBanner;
}
