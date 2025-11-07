package com.qunar.marketing.resource.platform.position.engine.impl;

import com.gobrs.async.core.GobrsAsync;
import com.gobrs.async.core.common.domain.AsyncParam;
import com.gobrs.async.core.common.domain.AsyncResult;
import com.gobrs.async.core.config.ConfigFactory;
import com.gobrs.async.core.config.GobrsAsyncRule;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.engine.GobrsFacade;
import com.qunar.marketing.resource.platform.position.engine.StrategyEngine;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.utils.GobrsUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QMapConfig;

@Component
@Slf4j
public class GobrsStrategyEngine implements StrategyEngine {

    @QMapConfig(value = "pos_activity_config.properties", key = "activity_rule_result_get_timeout", defaultValue = "700")
    private long activityRuleResultGetTimeout = 700L;

    @Autowired
    private GobrsFacade gobrsFacade;

    @Autowired
    private GobrsAsync gobrsAsync;

    @Autowired
    private ConfigFactory configFactory;

    @Override
    public Boolean checkStrategyRuleExist(PromoteActivityStrategyHistoryDomain strategyHistoryDomain) {
        String finalRuleName = "rule_strategy_" + strategyHistoryDomain.getId();
        if (!gobrsFacade.ruleExist(finalRuleName)) {
            QMonitor.recordOne("resource_runtime_submit_task_rule_version_not_found_error");
            log.error("resource_runtime_submit_task_rule_version_not_found_error activityCode:{} version:{} strategyId:{}", strategyHistoryDomain.getActivityCode(), strategyHistoryDomain.getActivityVersion(), strategyHistoryDomain.getId());
            return false;
        }
        return true;
    }


    @Override
    public PositionStrategyContext.ResultInfo execute(String ruleName, PositionStrategyContext strategyContext) {
        try {
            GobrsAsyncRule rule = configFactory.getProcessRules().get(ruleName);
            PromoteActivityStrategyHistoryDomain strategy = strategyContext.getConfigInfo().getPromoteActivityStrategyHistoryDomain();
            log.info("开始执行策略组:活动code:{}, ruleName:{}, ruleContent:{}", strategy.getActivityCode(), rule.getName(), rule.getContent());
            gobrsAsync.go(ruleName, (AsyncParam<PositionStrategyContext>) () -> strategyContext, activityRuleResultGetTimeout);
            if (strategyContext.getResultInfo().getFinalStrategyHistoryDomain() != null) {
                log.info("[命中策略组]:资源位:{}, 活动code:{}, version:{}, ruleName:{}, ruleContent:{}, priority:{}", strategyContext.getResultInfo().getFinalActivityHistoryDomain().getResourceCode(),
                        strategy.getActivityCode(), strategy.getActivityVersion(), rule.getName(), rule.getContent(), strategy.getPriority());
            }
            return strategyContext.getResultInfo();
        } catch (Exception exception) {
            QMonitor.recordOne("execute_rule_error");
            log.error("策略组执行失败: ruleName:{}", ruleName, exception);
        }
        return null;
    }
}
