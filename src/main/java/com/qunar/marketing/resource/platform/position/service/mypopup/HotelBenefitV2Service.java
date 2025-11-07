package com.qunar.marketing.resource.platform.position.service.mypopup;

import com.qunar.marketing.resource.platform.api.invoker.BenefitPopUpV2DqInvoker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;
import qunar.ucenter.homefront.hotelflow.api.BenefitPopup;
import qunar.ucenter.homefront.hotelflow.api.CommonParam;

import javax.annotation.Resource;

@Slf4j
@Service
public class HotelBenefitV2Service extends HotelDataService{

    @Resource
    private BenefitPopUpV2DqInvoker benefitPopUpV2DqInvoker;

    @QMapConfig(value = "resource.properties", key = "benefitPopUpV2DqSwitch", defaultValue = "false")
    private static boolean benefitPopUpV2DqSwitch;

    public BenefitPopup getBenefitPopupData(String uuid, String scene, CommonParam commonParam) {
        if (!benefitPopUpV2DqSwitch) {
            return remoteInvoker.getBenefitPopupDataV2(uuid, scene, commonParam);
        }
        return benefitPopUpV2DqInvoker.getBenefitPopUp(commonParam, uuid, scene);
    }
}
