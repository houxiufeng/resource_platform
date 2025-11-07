package com.qunar.marketing.resource.platform.api.invoker;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.config.RemoteInvokerPropertyConfig;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Service;
import qunar.ucenter.homefront.hotelflow.api.BenefitPopup;
import qunar.ucenter.homefront.hotelflow.api.CommonParam;
import qunar.ucenter.homefront.hotelflow.api.HotelFlowParam;
import qunar.ucenter.homefront.hotelflow.api.ResultVO;

import java.util.Map;
import java.util.Optional;

/**
 * @author xiaokai.lin
 * @date 2025/1/8 14:26
 */
@Slf4j
@Service
@DependsOn("invokerConfig")
public class BenefitPopUpDqInvoker extends BaseDataQueryInvoker<BenefitPopup, HotelFlowParam> {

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
            log.info("benefit_popup_resp_error, params={}", JsonUtils.toJson(params));
            QMonitor.recordOne("benefit_popup_resp_error");
            return null;
        }
        return benefitPopupResult.getData();
    }

    @Override
    public String getCacheKey(HotelFlowParam params) {
        return String.format("bpu_%s_%s", params.getUuid(), params.getScene());
    }

    public BenefitPopup getBenefitPopUp(CommonParam commonParam, String uuid, String scene) {
        HotelFlowParam hotelFlowParam = buildHotelFlowParam(commonParam, uuid, scene);
        return Optional.ofNullable(hotelFlowParam).map(param -> query(hotelFlowParam)).orElse(null);
    }

    public static HotelFlowParam buildHotelFlowParam(CommonParam commonParam, String uuid, String scene) {
        if (commonParam == null || StringUtils.isBlank(uuid) || StringUtils.isBlank(scene)) {
            return null;
        }
        HotelFlowParam hotelFlowParam = new HotelFlowParam();
        hotelFlowParam.setCommonParam(commonParam);
        hotelFlowParam.setScene(scene);
        hotelFlowParam.setUuid(uuid);
        hotelFlowParam.setPopupVersion(RemoteInvokerPropertyConfig.POPUP_VERSION);
        return hotelFlowParam;
    }
}
