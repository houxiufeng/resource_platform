package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs;

import com.gobrs.async.core.anno.Task;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.engine.AbstractPositionStrategy;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyResult;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;

@Task(value = StrategyGroupEndStrategy.STRATEGY_GROUP_END_STRATEGY_GROUP_NAME)
@Slf4j
public class StrategyGroupEndStrategy extends AbstractPositionStrategy {

    public static final String STRATEGY_GROUP_END_STRATEGY_GROUP_NAME = "strategyGroupEndStrategy";

    @SneakyThrows
    @Override
    protected PositionStrategyResult doExecute(PositionStrategyContext strategyParam) {
        //前置节点是否执行成功
        PositionStrategyResult result = new PositionStrategyResult();
        result.setExecSuccess(true);
        result.setResult(true);
        strategyParam.getResultInfo().setFinalActivityHistoryDomain(strategyParam.getConfigInfo().getPromoteActivityHistoryDomain());
        strategyParam.getResultInfo().setOriginActivityStrategy(strategyParam.getConfigInfo().getOriginActivityStrategy());
        strategyParam.getResultInfo().setFinalStrategyHistoryDomain(strategyParam.getConfigInfo().getPromoteActivityStrategyHistoryDomain());
        return result;

    }

}
