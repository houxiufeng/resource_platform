package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs;

import com.gobrs.async.core.anno.Task;
import com.qunar.marketing.resource.platform.position.demo.ConditionConfig;
import com.qunar.marketing.resource.platform.position.demo.CrowdCondition;
import com.qunar.marketing.resource.platform.position.demo.StrategyInstanceConfig;
import com.qunar.marketing.resource.platform.position.engine.AbstractPositionStrategy;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyResult;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;

import java.util.List;
import java.util.Map;

@Task(value = "bdSource")
@Slf4j
@StrategyInfo(name = "渠道来源", code = "bdSource", desc = "渠道来源")
//该策略已经合并至StaticParamStrategy
@Deprecated
public class BdSourceStrategy extends AbstractPositionStrategy {

    @SneakyThrows
    @Override
    protected PositionStrategyResult doExecute(PositionStrategyContext strategyParam) {
        Map<Object, StrategyInstanceConfig> taskConfig = strategyParam.getConfigInfo().getTaskConfig();
        StrategyInstanceConfig strategyInstanceConfig = taskConfig.get(this);
        ConditionConfig conditionConfig = strategyInstanceConfig.getConditionConfig();
        String bdSource = strategyParam.getUserRequestContext().getBdSource();
        // 和前端约定好了 value1 是否登录 bdSource  枚举类BdSourceEnum
        if (conditionConfig.getValue1().equals(bdSource)) {
            return createSuccessResult(strategyParam, String.format("bdSource=%s,value1=%s", bdSource, conditionConfig.getValue1()));
        }
        return createFailedResult(strategyParam, String.format("bdSource=%s,value1=%s", bdSource, conditionConfig.getValue1()));
    }

}
