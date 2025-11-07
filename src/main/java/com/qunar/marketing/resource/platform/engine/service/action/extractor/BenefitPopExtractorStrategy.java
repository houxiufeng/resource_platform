package com.qunar.marketing.resource.platform.engine.service.action.extractor;

import com.google.common.collect.Lists;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.engine.model.ActionResult;
import com.qunar.marketing.resource.platform.position.model.popup.BasePopInfo;
import com.qunar.marketing.resource.platform.position.model.popup.HotelBenefitPopupVo;
import com.qunar.marketing.resource.platform.position.model.popup.ImageLottiePopVo;
import org.springframework.stereotype.Service;
import qunar.ucenter.homefront.hotelflow.api.BenefitPopup;
import qunar.ucenter.homefront.hotelflow.api.HotelBenefitBanner;

import java.util.Objects;

/**
 * @Author zichengc.li
 * @Date 2025/3/20 11:52
 * @Description
 */
@Service("benefitPopExtractorStrategy")
public class BenefitPopExtractorStrategy implements ExtractorHandleStrategy<BenefitPopup> {

    public static final String ACTIVITY_ID = "exchange";

    public static final String ACTIVITY_ID_NEW = "exchange_new";

    public static final String BUSINESS_TYPE = "flightHotel";


    @Override
    public ActionResult handle(ActionContext actionContext, BenefitPopup benefitPopup) {
        BasePopInfo hotelBenefitData = ingestData(benefitPopup);
        if (Objects.isNull(hotelBenefitData)) {
            return ActionResult.fail(FailReasonEnum.RESULT_EMPTY);
        }
        hotelBenefitData.setResourceActivityCode(actionContext.getStrategyConfig().getActivityCode());

        actionContext.getStrategyConfig().setContentConfig(JsonUtils.toJson(Lists.newArrayList(hotelBenefitData)));
        return ActionResult.success();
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
