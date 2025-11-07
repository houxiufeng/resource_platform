package com.qunar.marketing.resource.platform.position.service.mypopup;

import com.qunar.marketing.resource.platform.api.invoker.BenefitPopUpDqInvoker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;
import qunar.ucenter.homefront.hotelflow.api.BenefitPopup;
import qunar.ucenter.homefront.hotelflow.api.CommonParam;

import javax.annotation.Resource;

@Slf4j
@Service
public class HotelBenefitService extends HotelDataService{

    @Resource
    private BenefitPopUpDqInvoker benefitPopUpDqInvoker;

    @QMapConfig(value = "resource.properties", key = "benefitPopUpDqSwitch", defaultValue = "false")
    private static boolean benefitPopUpDqSwitch;

    public BenefitPopup getBenefitPopupData(String uuid, String scene, CommonParam commonParam) {
        if (!benefitPopUpDqSwitch) {
            return remoteInvoker.getBenefitPopupData(uuid, scene, commonParam);
        }
        return benefitPopUpDqInvoker.getBenefitPopUp(commonParam, uuid, scene);
    }
}
