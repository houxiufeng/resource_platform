package com.qunar.marketing.resource.platform.engine.service.rule;

import com.gobrs.async.core.anno.Task;
import com.qunar.marketing.resource.platform.api.invoker.MemberSysPopDqInvoker;
import com.qunar.marketing.resource.platform.engine.constants.RuleConstant;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.RuleConfig;
import com.qunar.marketing.resource.platform.engine.model.RuleContext;
import com.qunar.marketing.resource.platform.engine.model.RuleResult;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import lombok.extern.slf4j.Slf4j;

import javax.annotation.Resource;
import java.util.concurrent.ExecutionException;

/**
 * 会员系统判断是否弹框
 */
@Slf4j
@Task(value = RuleConstant.MEMBER_SYS_POP_RULE)
@StrategyInfo(name = "会员系统弹框", code = RuleConstant.MEMBER_SYS_POP_RULE, desc = "会员系统弹框")
public class MemberSysPopRuleStrategy extends AbstractRuleStrategy {

    @Resource
    private MemberSysPopDqInvoker memberSysPopDqInvoker;

    @Override
    public RuleResult doExecute(RuleContext ruleContext, RuleConfig ruleConfig) throws ExecutionException {
        boolean showPop = memberSysPopDqInvoker.showPop(ruleContext.getReqContext().getUserName());
        if (showPop) {
            return successResult();
        }
        return failResult(FailReasonEnum.CHECK_NO_PASS);
    }

}
