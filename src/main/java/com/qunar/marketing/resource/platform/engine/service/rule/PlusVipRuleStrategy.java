package com.qunar.marketing.resource.platform.engine.service.rule;

import com.gobrs.async.core.anno.Task;
import com.qunar.marketing.resource.platform.api.invoker.PlusVipDqInvoker;
import com.qunar.marketing.resource.platform.engine.constants.RuleConstant;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.RuleConfig;
import com.qunar.marketing.resource.platform.engine.model.RuleContext;
import com.qunar.marketing.resource.platform.engine.model.RuleResult;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import lombok.extern.slf4j.Slf4j;

import javax.annotation.Resource;
import java.util.List;

/**
 * 判断是否plus会员
 */
@Slf4j
@Task(value = RuleConstant.PLUS_VIP_RULE)
@StrategyInfo(name = "是否vip会员", code = RuleConstant.PLUS_VIP_RULE, desc = "是否vip会员")
public class PlusVipRuleStrategy extends AbstractRuleStrategy {

    @Resource
    private PlusVipDqInvoker plusVipDqInvoker;


    @Override
    public RuleResult doExecute(RuleContext ruleContext, RuleConfig ruleConfig) throws Exception {
        String userName = ruleContext.getReqContext().getUserName();
        List<PlusVipDqInvoker.VipUserInfo> vipUserInfos = plusVipDqInvoker.queryVipUserInfoList(userName);
        if (vipUserInfos == null || vipUserInfos.isEmpty()) {
            return failResult(FailReasonEnum.RESULT_EMPTY);
        }

        return successResult();
    }


}
