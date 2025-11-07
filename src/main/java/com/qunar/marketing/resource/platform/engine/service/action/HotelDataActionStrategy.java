package com.qunar.marketing.resource.platform.engine.service.action;

import com.google.common.collect.Lists;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.BenefitPopUpDqInvoker;
import com.qunar.marketing.resource.platform.api.invoker.BenefitPopUpV2DqInvoker;
import com.qunar.marketing.resource.platform.common.model.BParam;
import com.qunar.marketing.resource.platform.common.model.Cparam;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.engine.constants.ActionConstant;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.engine.model.ActionResult;
import com.qunar.marketing.resource.platform.engine.service.action.AbstractActionStrategy;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.model.popup.BasePopInfo;
import com.qunar.marketing.resource.platform.position.model.popup.HotelBenefitPopupVo;
import com.qunar.marketing.resource.platform.position.model.popup.ImageLottiePopVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import qunar.ucenter.homefront.hotelflow.api.BenefitPopup;
import qunar.ucenter.homefront.hotelflow.api.CommonParam;
import qunar.ucenter.homefront.hotelflow.api.HotelBenefitBanner;

import javax.annotation.Resource;
import java.util.Optional;


/**
 * @Author zichengc.li
 * @Date 2025/2/27 10:17
 * @Description 酒店福利日弹窗-策略
 */
@Slf4j
@Service("hotelDataAction")
public class HotelDataActionStrategy extends AbstractActionStrategy {

    public static final String ACTIVITY_ID = "exchange";

    public static final String ACTIVITY_ID_NEW = "exchange_new";

    public static final String BUSINESS_TYPE = "flightHotel";

    public static final String V1 = "v1";

    public static final String V2 = "v2";

    @Resource
    private BenefitPopUpDqInvoker benefitPopUpDqInvoker;

    @Resource
    private BenefitPopUpV2DqInvoker benefitPopUpV2DqInvoker;


    @Override
    public ActionResult doExecute(ActionContext ruleContext) throws Exception {
        UserRequestContext userRequestContext = ruleContext.getReqContext();
        BParam bParam = Optional.ofNullable(userRequestContext.getBParam()).map(s -> JsonUtils.fromJson(s, BParam.class)).orElse(null);
        CommonUtils.checkNotNull(bParam, "bParam is null", "HotelDataActionStrategy_bParam_null");
        Cparam cparam = Optional.ofNullable(userRequestContext.getCParam()).map(s -> JsonUtils.fromJson(s, Cparam.class)).orElse(null);
        CommonUtils.checkNotNull(cparam, "cparam is null", "HotelDataActionStrategy_cParam_null");
        String uuid = bParam.getUuid();
        String userName = userRequestContext.getUserName();
        if (null == uuid) {
            log.info("HotelDataActionStrategy_uuid_isNull, userName={}", userName);
            QMonitor.recordOne("HotelDataActionStrategy_uuid_isNull");
            return failResult(FailReasonEnum.UUID_EMPTY);
        }

        //ucenter_my  #弹框1, public_my_page_inter_hotel  #弹框2, ucenter_my_float  #浮标1, public_my_page_inter_hotel_float  #浮标2
        String scene = CommonUtils.getConfigParam(ruleContext, ActionConstant.SCENE);
        String version = CommonUtils.getConfigParam(ruleContext, ActionConstant.VERSION);
        if (StringUtils.isAnyBlank(scene, version)) {
            log.info("HotelDataActionStrategy_param_isNull, userName={}, scene={}, version={}", userName, scene, version);
            QMonitor.recordOne("HotelDataActionStrategy_param_isNull");
            return failResult(FailReasonEnum.PARAM_MISSING, String.format("scene=%s, version=%s", scene, version));
        }

        CommonParam commonParam = new CommonParam();
        BeanUtils.copyProperties(cparam, commonParam);
        BenefitPopup benefitPopup = getBenefitPopupData(uuid, scene, commonParam, version);
        if (null == benefitPopup) {
            log.info("getBenefitPopupData_isNull, userName={}, scene={}, version={}, uuid={}", userName, scene, version, uuid);
            QMonitor.recordOne("getBenefitPopupData_isNull");
            return failResult(FailReasonEnum.RESULT_EMPTY, String.format("userName=%s, scene=%s, version=%s, uuid=%s, commonParam=%s", userName, scene, version, uuid, JsonUtils.toJson(commonParam)));
        }
        BasePopInfo hotelBenefitData = ingestData(benefitPopup);
        hotelBenefitData.setResourceActivityCode(ruleContext.getStrategyConfig().getActivityCode());
        ruleContext.getStrategyConfig().setContentConfig(JsonUtils.toJson(Lists.newArrayList(hotelBenefitData)));
        return successResult();
    }


    public BenefitPopup getBenefitPopupData(String uuid, String scene, CommonParam commonParam, String version) {
        if (V1.equals(version)) {
            return benefitPopUpDqInvoker.getBenefitPopUp(commonParam, uuid, scene);
        }
        if (V2.equals(version)) {
            return benefitPopUpV2DqInvoker.getBenefitPopUp(commonParam, uuid, scene);
        }
        return null;
    }


    private BasePopInfo ingestData(BenefitPopup benefitPopup) {

        // 弹窗类型: 0-都不展示, 1-弹窗, 2-浮标, 3-砸蛋弹窗, 4-banner, 5-99酒店打包弹窗
        if (benefitPopup.getShowType() == 3) {
            return getShowType3(benefitPopup);
        }
        if (benefitPopup.getShowType() == 16) {
            return getShowType16(benefitPopup);
        }
        if (benefitPopup.getShowType() == 2) {
            return getShowType2(benefitPopup);
        }
        return null;
    }


    private HotelBenefitPopupVo getShowType3(BenefitPopup benefitPopup) {
        HotelBenefitPopupVo hotelBenefitPopupVo = new HotelBenefitPopupVo();
        hotelBenefitPopupVo.setBanner(benefitPopup.getBanner());
        hotelBenefitPopupVo.setBenefitModule(benefitPopup.getBenefitModule());
        hotelBenefitPopupVo.setPopType(3);
        hotelBenefitPopupVo.setActivityId(ACTIVITY_ID);
        hotelBenefitPopupVo.setBusinessType(BUSINESS_TYPE);
        return hotelBenefitPopupVo;
    }


    private HotelBenefitPopupVo getShowType16(BenefitPopup benefitPopup) {
        HotelBenefitPopupVo hotelBenefitPopupVo = new HotelBenefitPopupVo();
        hotelBenefitPopupVo.setPopType(16);
        hotelBenefitPopupVo.setSingleBanner(benefitPopup.getSingleLottieShow());
        hotelBenefitPopupVo.setActivityId(ACTIVITY_ID_NEW);
        hotelBenefitPopupVo.setBusinessType(BUSINESS_TYPE);
        return hotelBenefitPopupVo;
    }


    private ImageLottiePopVo getShowType2(BenefitPopup benefitPopup) {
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
