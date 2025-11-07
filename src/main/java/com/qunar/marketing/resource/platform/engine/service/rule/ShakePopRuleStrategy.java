package com.qunar.marketing.resource.platform.engine.service.rule;

import com.gobrs.async.core.anno.Task;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.MessageRecognitionDqInvoker;
import com.qunar.marketing.resource.platform.common.model.BParam;
import com.qunar.marketing.resource.platform.common.model.ShakePopupVo;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.engine.constants.RuleConstant;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.RuleConfig;
import com.qunar.marketing.resource.platform.engine.model.RuleContext;
import com.qunar.marketing.resource.platform.engine.model.RuleResult;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import lombok.extern.slf4j.Slf4j;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;
import java.util.Objects;
import java.util.Optional;

/**
 * @Author zichengc.li
 * @Date 2025/3/20 14:43
 * @Description
 */
@Slf4j
@Task(value = RuleConstant.SHAKE_POP_RULE)
@StrategyInfo(name = "分享助力弹窗", code = RuleConstant.SHAKE_POP_RULE, desc = "分享助力弹窗")
public class ShakePopRuleStrategy extends AbstractRuleStrategy {

    private static final String SHAKE = "shake";

    @QMapConfig(value = "resource.properties", key = "shake.pop.scenes", defaultValue = "my_page")
    private static String scenes;

    @QMapConfig(value = "resource.properties", key = "shake.pop.scenesType", defaultValue = "shark")
    private static String scenesType;

    @Resource
    private MessageRecognitionDqInvoker messageRecognitionDqInvoker;


    @Override
    public RuleResult doExecute(RuleContext ruleContext, RuleConfig ruleConfig) throws Exception {
        BParam bParam = Optional.ofNullable(ruleContext.getReqContext().getBParam()).map(s -> JsonUtils.fromJson(s, BParam.class)).orElse(null);
        if (bParam == null || !SHAKE.equals(bParam.getBusinessSource())) {
            log.info("shakePopStrategy businessSource is not shake, businessSource={}, userName={}", bParam.getBusinessSource(), ruleContext.getReqContext().getUserName());
            return failResult(FailReasonEnum.PARAM_ILLEGAL);
        }
        ShakePopupVo shakePopupVo = messageRecognitionDqInvoker.queryShakePopupData(scenes, scenesType, "");
        if (Objects.isNull(shakePopupVo)) {
            return failResult(FailReasonEnum.RESULT_EMPTY);
        }

        String extractor = CommonUtils.getConfigParam(ruleConfig, RuleConstant.EXTRACTOR);
        return successResultWithExtractor(ruleContext, extractor, shakePopupVo);
    }


}
