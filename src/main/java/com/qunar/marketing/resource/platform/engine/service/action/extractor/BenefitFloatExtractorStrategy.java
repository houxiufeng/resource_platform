package com.qunar.marketing.resource.platform.engine.service.action.extractor;

import com.google.common.collect.Lists;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.engine.model.ActionResult;
import com.qunar.marketing.resource.platform.position.model.popup.ImageLottiePopVo;
import org.springframework.stereotype.Service;
import qunar.ucenter.homefront.hotelflow.api.BenefitPopup;
import qunar.ucenter.homefront.hotelflow.api.HotelBenefitBanner;

import java.util.Objects;

import static com.qunar.marketing.resource.platform.position.service.mypopup.HotelDataService.ACTIVITY_ID;
import static com.qunar.marketing.resource.platform.position.service.mypopup.HotelDataService.BUSINESS_TYPE;

/**
 * @Author zichengc.li
 * @Date 2025/3/21 15:07
 * @Description
 */
@Service("benefitFloatExtractorStrategy")
public class BenefitFloatExtractorStrategy implements ExtractorHandleStrategy<BenefitPopup> {


    @Override
    public ActionResult handle(ActionContext actionContext, BenefitPopup benefitPopup) {
        ImageLottiePopVo imageLottiePopVo = ingestData(benefitPopup);
        if (Objects.isNull(imageLottiePopVo)) {
            return ActionResult.fail(FailReasonEnum.RESULT_EMPTY);
        }
        imageLottiePopVo.setResourceActivityCode(actionContext.getStrategyConfig().getActivityCode());

        actionContext.getStrategyConfig().setContentConfig(JsonUtils.toJson(Lists.newArrayList(imageLottiePopVo)));
        return ActionResult.success();
    }


    private ImageLottiePopVo ingestData(BenefitPopup benefitPopup) {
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

