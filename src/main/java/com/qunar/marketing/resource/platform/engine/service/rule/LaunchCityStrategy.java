package com.qunar.marketing.resource.platform.engine.service.rule;

import com.gobrs.async.core.anno.Task;
import com.qunar.marketing.resource.platform.common.constants.CommonConstant;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.engine.constants.RuleConstant;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.RuleConfig;
import com.qunar.marketing.resource.platform.engine.model.RuleContext;
import com.qunar.marketing.resource.platform.engine.model.RuleResult;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

@Task(value = RuleConstant.LAUNCH_CITY_RULE)
@Slf4j
@StrategyInfo(name = "投放城市策略", code = RuleConstant.LAUNCH_CITY_RULE, desc = "投放城市策略")
public class LaunchCityStrategy extends AbstractRuleStrategy {

    @Override
    public RuleResult doExecute(RuleContext ruleContext, RuleConfig ruleConfig) {
        // 获取上下文参数
        UserRequestContext userRequestContext = ruleContext.getReqContext();
        ruleContext.getResourceContext().setStrategy(this.getClass().getSimpleName());

        String departure = userRequestContext.getDeparture();
        //用户输入为空 ,返回失败
        if (StringUtils.isBlank(departure)) {
            return failResult(FailReasonEnum.CONFIG_GET_NULL);
        }

        String launchCity = CommonUtils.getConfigParam(ruleConfig, RuleConstant.LAUNCH_CITY);
       //配置为all的话代表所有城市都生效
        if (CommonConstant.ALL.equals(launchCity)) {
            return successResult();
        }

        //投放城市配置为空
        if (StringUtils.isBlank(launchCity)) {
            return failResult(FailReasonEnum.CONFIG_GET_NULL);
        }

        if (launchCity.contains(departure)) {
            return successResult();
        }

        return failResult(FailReasonEnum.KEYWORD_MISSED);
    }
}
