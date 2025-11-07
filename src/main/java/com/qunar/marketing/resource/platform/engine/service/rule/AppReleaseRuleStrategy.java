package com.qunar.marketing.resource.platform.engine.service.rule;

import com.gobrs.async.core.anno.Task;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.model.BParam;
import com.qunar.marketing.resource.platform.common.model.Cparam;
import com.qunar.marketing.resource.platform.engine.constants.RuleConstant;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.RuleConfig;
import com.qunar.marketing.resource.platform.engine.model.RuleContext;
import com.qunar.marketing.resource.platform.engine.model.RuleResult;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.unceter.release.client.ReleaseClient;
import lombok.extern.slf4j.Slf4j;

/**
 * 判断是否发版，例如，用在我的弹框上，发版的时候不让弹
 */
@Slf4j
@Task(value = RuleConstant.APP_RELEASE_RULE)
@StrategyInfo(name = "app发版", code = RuleConstant.APP_RELEASE_RULE, desc = "判断App客户端是否发版")
public class AppReleaseRuleStrategy extends AbstractRuleStrategy {

    @Override
    public RuleResult doExecute(RuleContext ruleContext, RuleConfig ruleConfig) {
        UserRequestContext userRequestContext = ruleContext.getReqContext();
        Cparam cparam = JsonUtils.fromJson(userRequestContext.getCParam(), Cparam.class);
        BParam bparam = JsonUtils.fromJson(userRequestContext.getBParam(), BParam.class);
        if (cparam == null || bparam == null) {
            return failResult(FailReasonEnum.PARAM_MISSING, "b参或者c参缺失");
        }
        boolean isRelease = ReleaseClient.queryIsRelease(cparam.getVid(), cparam.getPid(), bparam.getRcid());
        log.info("AppReleaseService vid:{}, pid:{}, rcid:{}, isRelease:{}", cparam.getVid(), cparam.getPid(), bparam.getRcid(), isRelease);
        //如果是发版中，一般不让弹框或者其他不让做的事
        if (isRelease) {
            return failResult(FailReasonEnum.APP_RELEASE);
        }
        return successResult();
    }

}
