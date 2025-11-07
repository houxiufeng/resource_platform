package com.qunar.marketing.resource.platform.engine.service.rule;

import com.gobrs.async.core.anno.Task;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.BenefitPopUpDqInvoker;
import com.qunar.marketing.resource.platform.api.invoker.BenefitPopUpV2DqInvoker;
import com.qunar.marketing.resource.platform.common.model.BParam;
import com.qunar.marketing.resource.platform.common.model.Cparam;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.engine.constants.ActionConstant;
import com.qunar.marketing.resource.platform.engine.constants.RuleConstant;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.RuleConfig;
import com.qunar.marketing.resource.platform.engine.model.RuleContext;
import com.qunar.marketing.resource.platform.engine.model.RuleResult;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import qunar.ucenter.homefront.hotelflow.api.BenefitPopup;
import qunar.ucenter.homefront.hotelflow.api.CommonParam;

import javax.annotation.Resource;
import java.util.Objects;
import java.util.Optional;

/**
 * @Author zichengc.li
 * @Date 2025/3/20 11:29
 * @Description
 */
@Slf4j
@Task(value = RuleConstant.BENEFIT_POP_RULE)
@StrategyInfo(name = "福利弹窗", code = RuleConstant.BENEFIT_POP_RULE, desc = "福利弹窗")
public class BenefitPopRuleStrategy extends AbstractRuleStrategy {

    public static final String V1 = "v1";

    public static final String V2 = "v2";

    @Resource
    private BenefitPopUpDqInvoker benefitPopUpDqInvoker;

    @Resource
    private BenefitPopUpV2DqInvoker benefitPopUpV2DqInvoker;


    @Override
    public RuleResult doExecute(RuleContext ruleContext, RuleConfig ruleConfig) throws Exception {
        UserRequestContext userRequestContext = ruleContext.getReqContext();
        BParam bParam = Optional.ofNullable(userRequestContext.getBParam()).map(s -> JsonUtils.fromJson(s, BParam.class)).orElse(null);
        Cparam cparam = Optional.ofNullable(userRequestContext.getCParam()).map(s -> JsonUtils.fromJson(s, Cparam.class)).orElse(null);
        if (Objects.isNull(bParam) || Objects.isNull(cparam)) {
            QMonitor.recordOne("benefitPopRuleStrategy_b_or_c_empty");
            return failResult(FailReasonEnum.PARAM_MISSING, "b参或c参为空");
        }
        String uuid = bParam.getUuid();
        String userName = userRequestContext.getUserName();
        if (null == uuid) {
            QMonitor.recordOne("benefitPopRuleStrategy_uuid_isNull");
            return failResult(FailReasonEnum.UUID_EMPTY);
        }

        //ucenter_my  #弹框1, public_my_page_inter_hotel  #弹框2, ucenter_my_float  #浮标1, public_my_page_inter_hotel_float  #浮标2
        String scene = CommonUtils.getConfigParam(ruleConfig, ActionConstant.SCENE);
        String version = CommonUtils.getConfigParam(ruleConfig, ActionConstant.VERSION);
        String extractor = CommonUtils.getConfigParam(ruleConfig, RuleConstant.EXTRACTOR);
        if (StringUtils.isAnyBlank(scene, version, extractor)) {
            QMonitor.recordOne("benefitPopRuleStrategy_param_isNull");
            return failResult(FailReasonEnum.PARAM_MISSING, String.format("scene=%s, version=%s", scene, version));
        }

        CommonParam commonParam = new CommonParam();
        BeanUtils.copyProperties(cparam, commonParam);
        BenefitPopup benefitPopup = getBenefitPopupData(uuid, scene, commonParam, version);
        if (null == benefitPopup) {
            QMonitor.recordOne("benefitPopRuleStrategy_getBenefitPopupData_isNull");
            return failResult(FailReasonEnum.RESULT_EMPTY, String.format("userName=%s, scene=%s, version=%s, uuid=%s, commonParam=%s", userName, scene, version, uuid, JsonUtils.toJson(commonParam)));
        }

        return successResultWithExtractor(ruleContext, extractor, benefitPopup);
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


}
