package com.qunar.marketing.resource.platform.position.service.mypopup;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.marketing.resource.platform.common.model.BParam;
import com.qunar.marketing.resource.platform.common.model.Cparam;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.model.RemoteServiceInfo;
import com.qunar.marketing.resource.platform.position.model.popup.BasePopInfo;
import com.qunar.marketing.resource.platform.position.service.ingest.Ingestor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import qunar.ucenter.homefront.hotelflow.api.BenefitPopup;
import qunar.ucenter.homefront.hotelflow.api.CommonParam;

import java.util.Optional;

@Slf4j
public abstract class HotelDataService extends AbstractPopupDataService {

    public static final String ACTIVITY_ID = "exchange";
    public static final String ACTIVITY_ID_NEW = "exchange_new";
    public static final String BUSINESS_TYPE = "flightHotel";
    @Override
    public BasePopInfo getPopInfo(String userName, PositionStrategyContext strategyContext, RemoteServiceInfo remoteServiceInfo, Cparam cparam, BParam bparam) {
        String uuid = bparam.getUuid();
        if (null == uuid) {
            log.info("HotelDataService_uuid_isNull, userName:{}", userName);
            QMonitor.recordOne("HotelDataService_uuid_isNull");
            return null;
        }

        //ucenter_my  #弹框1, public_my_page_inter_hotel_float  #弹框2, ucenter_my_float   #浮标
        String scene = getFromParam(remoteServiceInfo, "scene");
        if (scene == null) {
            log.info("HotelDataService_scene_isNull, userName:{}", userName);
            QMonitor.recordOne("HotelDataService_scene_isNull");
            return null;
        }

        CommonParam commonParam = new CommonParam();
        BeanUtils.copyProperties(cparam, commonParam);
        BenefitPopup benefitPopup = getBenefitPopupData(uuid, scene, commonParam);
        if (null == benefitPopup) {
            return null;
        }

        Ingestor<BasePopInfo, BenefitPopup> basePopInfoIngestor = getIngestor(remoteServiceInfo.getIngestor());
        return basePopInfoIngestor.ingestData(benefitPopup, null, strategyContext, remoteServiceInfo);
    }

    public abstract BenefitPopup getBenefitPopupData(String uuid, String scene, CommonParam commonParam);

}
