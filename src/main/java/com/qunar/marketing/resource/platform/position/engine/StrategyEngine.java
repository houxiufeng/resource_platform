package com.qunar.marketing.resource.platform.position.engine;

import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;

public interface StrategyEngine {


    Boolean checkStrategyRuleExist(PromoteActivityStrategyHistoryDomain strategyHistoryDomain);

    PositionStrategyContext.ResultInfo execute(String ruleName, PositionStrategyContext strategyContext);

}
