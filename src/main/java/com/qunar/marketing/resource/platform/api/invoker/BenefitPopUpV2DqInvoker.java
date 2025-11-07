package com.qunar.marketing.resource.platform.api.invoker;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Service;
import qunar.ucenter.homefront.hotelflow.api.BenefitPopup;
import qunar.ucenter.homefront.hotelflow.api.CommonParam;
import qunar.ucenter.homefront.hotelflow.api.HotelFlowParam;
import qunar.ucenter.homefront.hotelflow.api.ResultVO;

import java.util.Map;
import java.util.Optional;

import static com.qunar.marketing.resource.platform.api.invoker.BenefitPopUpDqInvoker.buildHotelFlowParam;

/**
 * @author xiaokai.lin
 * @date 2025/1/8 15:04
 */
@Slf4j
@Service
@DependsOn("invokerConfig")
public class BenefitPopUpV2DqInvoker extends BaseDataQueryInvoker<BenefitPopup, HotelFlowParam> {


    @Override
    public Map<String, String> buildParamToMap(HotelFlowParam params) throws Exception {
        return null;
    }

    @Override
    public String buildParamToJson(HotelFlowParam params) throws Exception {
        return JsonUtils.toJson(params);
    }

    @Override
    public BenefitPopup parseResult(HotelFlowParam params, String response) throws Exception {
        ResultVO<BenefitPopup> benefitPopupResult = JsonUtils.fromJson(response, JsonUtils.buildParametricType(ResultVO.class, BenefitPopup.class));
        if (benefitPopupResult == null || benefitPopupResult.getCode() != 0) {
            log.info("benefit_popup_v2_resp_error, params={}", JsonUtils.toJson(params));
            QMonitor.recordOne("benefit_popup_v2_resp_error");
            return null;
        }
        return benefitPopupResult.getData();
    }

    @Override
    public String getCacheKey(HotelFlowParam params) {
        return String.format("bpu2_%s_%s", params.getUuid(), params.getScene());
    }

    public BenefitPopup getBenefitPopUp(CommonParam commonParam, String uuid, String scene) {
        HotelFlowParam hotelFlowParam = buildHotelFlowParam(commonParam, uuid, scene);
        return Optional.ofNullable(hotelFlowParam).map(param -> query(hotelFlowParam)).orElse(null);
    }
}
