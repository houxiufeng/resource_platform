package com.qunar.marketing.resource.platform.engine.service.rule;

import com.gobrs.async.core.anno.Task;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.engine.constants.RuleConstant;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.RuleConfig;
import com.qunar.marketing.resource.platform.engine.model.RuleContext;
import com.qunar.marketing.resource.platform.engine.model.RuleResult;
import com.qunar.marketing.resource.platform.position.config.StaticParamStrategyConfig;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.engine.strategy.gobrs.staticParam.StaticStrategy;
import lombok.extern.slf4j.Slf4j;

import javax.annotation.Resource;
import java.util.Map;
import java.util.concurrent.ExecutionException;

/**
 * @Author zichengc.li
 * @Date 2024/12/26 11:42
 * @Description
 */
@Slf4j
@Task(value = RuleConstant.FEATURE_PARAM_RULE)
@StrategyInfo(name = "特征参数", code = RuleConstant.FEATURE_PARAM_RULE, desc = "特征参数过滤")
public class FeatureParamRuleStrategy extends AbstractRuleStrategy {

    @Resource
    private Map<String, StaticStrategy> staticStrategyMap;


    @Override
    public RuleResult doExecute(RuleContext ruleContext, RuleConfig ruleConfig) throws ExecutionException {
        // 获取策略配置
        String staticKey = CommonUtils.getConfigParam(ruleConfig, RuleConstant.STATIC_KEY);
        String staticVal = CommonUtils.getConfigParam(ruleConfig, RuleConstant.STATIC_VAL);

        // 获取参数枚举
        StaticParamStrategyConfig.StaticParamStrategyData staticParamStrategy = StaticParamStrategyConfig.getStaticParamStrategy(staticKey);
        if (staticParamStrategy == null) {
            QMonitor.recordOne("staticParamStrategy_not_found");
            return failResult(FailReasonEnum.CONFIG_GET_NULL);
        }

        StaticStrategy staticStrategy = staticStrategyMap.get(staticParamStrategy.getStrategyService());
        if (staticStrategy == null) {
            QMonitor.recordOne("staticStrategy_implement_not_found");
            return failResult(FailReasonEnum.STRATEGY_GET_NULL);
        }

        // 参数静态校验
        boolean canPass = staticStrategy.checkParam(ruleContext.getReqContext(), staticParamStrategy.getFieldName(), staticVal);
        if (!canPass) {
            return failResult(FailReasonEnum.CHECK_NO_PASS, "配置值：" + staticKey + "=" + staticVal);
        }
        return successResult();
    }


}
