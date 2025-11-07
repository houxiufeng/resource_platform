package com.qunar.marketing.resource.platform.position.engine.action.sort;

import com.gobrs.async.core.anno.Task;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.marketing.resource.platform.position.demo.ConditionConfig;
import com.qunar.marketing.resource.platform.position.demo.StrategyInstanceConfig;
import com.qunar.marketing.resource.platform.position.engine.AbstractAction;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Arrays;
import java.util.Map;

@Task(value = "sort")
@Slf4j
@StrategyInfo(name = "排序", code = "sort", desc = "排序")
public class SortAction extends AbstractAction {

    @Autowired
    private Map<String, ResourceSort> resourceSortMap;
    @Override
    protected PositionStrategyResult doExecute(PositionStrategyContext strategyContext) {

        // 获取策略配置
        PositionStrategyContext.ConfigInfo configInfo = strategyContext.getConfigInfo();
        Map<Object, StrategyInstanceConfig> taskConfig = configInfo.getTaskConfig();
        StrategyInstanceConfig strategyInstanceConfig = taskConfig.get(this);
        ConditionConfig conditionConfig = strategyInstanceConfig.getConditionConfig();
        //intentionSort,loopSort
        String sorts = conditionConfig.getValue1();
        if (StringUtils.isBlank(sorts)) {
            return createActionResult(strategyContext, "do_nothing");
        }

        Arrays.stream(sorts.split(",")).forEach(sort -> {
            ResourceSort resourceSort = resourceSortMap.get(sort);
            if (resourceSort == null) {
                log.error("sort_implement_not_found, sort={}", sort);
                QMonitor.recordOne("sort_implement_not_found");
                return;
            }
            resourceSort.prepareData(strategyContext);

        });
        return createSuccessResult(strategyContext, String.format("execute_sorts=%s", sorts));
    }
}
