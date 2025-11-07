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
import java.util.Locale;
import java.util.Map;

@Task(value = "bizLine")
@Slf4j
@StrategyInfo(name = "业务线", code = "bizLine", desc = "业务线控制")
//该策略已经合并至StaticParamStrategy
@Deprecated
public class BizLineStrategy extends AbstractPositionStrategy {

    @Override
    public String checkMngParam(List<CrowdCondition> crowdConditionList) {
        return "";
    }

    @SneakyThrows
    @Override
    protected PositionStrategyResult doExecute(PositionStrategyContext strategyParam) {
        Map<Object, StrategyInstanceConfig> taskConfig = strategyParam.getConfigInfo().getTaskConfig();
        StrategyInstanceConfig strategyInstanceConfig = taskConfig.get(this);


        String biz = strategyParam.getUserRequestContext().getBiz();


        // 和前端约定好了 value1  是业务线 HOTEL,FLIGHT  枚举类AppletBizEnum
        ConditionConfig conditionConfig = strategyInstanceConfig.getConditionConfig();
        String bizConfig = conditionConfig.getValue1();
        if (bizConfig.contains(biz.toLowerCase(Locale.ROOT)) || bizConfig.contains(biz.toUpperCase(Locale.ROOT))) {
            return createSuccessResult(strategyParam, String.format("biz=%s,bizConfig=%s", biz, bizConfig));
        }
        return createFailedResult(strategyParam, String.format("biz=%s,bizConfig=%s", biz, bizConfig));
    }

}
