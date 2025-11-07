package com.qunar.marketing.resource.platform.engine.service.rule;

import com.gobrs.async.core.anno.Task;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.marketing.resource.platform.api.invoker.ApolloGroupDqInvoker;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.engine.constants.RuleConstant;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.RuleConfig;
import com.qunar.marketing.resource.platform.engine.model.RuleContext;
import com.qunar.marketing.resource.platform.engine.model.RuleResult;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import javax.annotation.Resource;

/**
 * 阿波罗分组调用
 *
 * @desc <a href="https://wiki.corp.qunar.com/pages/viewpage.action?pageId=934534850">...</a>
 */
@Slf4j
@Task(value = RuleConstant.APOLLO_GROUP_RULE)
@StrategyInfo(name = "apollo分组", code = RuleConstant.APOLLO_GROUP_RULE, desc = "apollo分组")
public class ApolloGroupRuleStrategy extends AbstractRuleStrategy {

    @Resource
    private ApolloGroupDqInvoker apolloGroupDqInvoker;


    @Override
    public RuleResult doExecute(RuleContext ruleContext, RuleConfig ruleConfig) {
        String groupName = CommonUtils.getConfigParam(ruleConfig, RuleConstant.GROUP_NAMES);
        String userName = ruleContext.getReqContext().getUserName();
        if (StringUtils.isAnyBlank(groupName, userName)) {
            QMonitor.recordOne("apollo_param_check_blank");
            log.info("apollo_param_check_blank, groupNames={}, userName={}", groupName, userName);
            return failResult(FailReasonEnum.PARAM_MISSING);
        }
        Boolean hitRes = apolloGroupDqInvoker.hitApolloGroup(userName, groupName);
        QMonitor.recordOne("apollo_group_check_resp_result_" + hitRes);
        return hitRes ? successResult() : failResult(FailReasonEnum.APOLLO_GROUP_CONDITION_NOT_MATCH);
    }


}
