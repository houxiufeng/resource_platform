package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs;

import com.gobrs.async.core.anno.Task;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.position.demo.ConditionConfig;
import com.qunar.marketing.resource.platform.position.demo.StrategyInstanceConfig;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.engine.AbstractPositionStrategy;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.engine.strategy.gobrs.ExternalDependency.ExternalDependencyService;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyResult;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import lombok.extern.slf4j.Slf4j;

import javax.annotation.Resource;
import java.util.Map;

/**
 * 外部依赖策略
 *
 * @author xiaokai.lin
 * @date 2024/3/1 10:29
 */
@Slf4j
@Task(value = "externalDependency")
@StrategyInfo(name = "外部依赖策略", code = "externalDependency", desc = "外部依赖策略")
public class ExternalDependencyStrategy extends AbstractPositionStrategy {


    @Resource
    Map<String, ExternalDependencyService> externalDependencyServiceMap;


    @Override
    protected PositionStrategyResult doExecute(PositionStrategyContext strategyContext) {
        // 获取配置信息
        PositionStrategyContext.ConfigInfo configInfo = strategyContext.getConfigInfo();
        Map<Object, StrategyInstanceConfig> taskConfig = configInfo.getTaskConfig();
        StrategyInstanceConfig strategyInstanceConfig = taskConfig.get(this);
        ConditionConfig conditionConfig = strategyInstanceConfig.getConditionConfig();
        String serviceName = conditionConfig.getValue1();

        ExternalDependencyService externalDependencyService = externalDependencyServiceMap.get(serviceName);
        if (externalDependencyService == null) {
            QMonitor.recordOne("externalDependencyService_null");
            return createFailedResult(strategyContext, String.format("serviceName=%s", serviceName));
        }
        Boolean check = externalDependencyService.isCheck(strategyContext);
        if (!check) {
            return createFailedResult(strategyContext, String.format("serviceName=%s", serviceName));
        }
        try {
            externalDependencyService.process(strategyContext);
        } catch (Exception e) {
            QMonitor.recordOne("externalDependencyService_process_error");
            log.error("外部依赖替换失败 参数：{}", JsonUtils.toJson(strategyContext.getUserRequestContext()), e);
        }

        // 用户已登录，策略校验失败
        return createSuccessResult(strategyContext, String.format("serviceName=%s", serviceName));
    }

}
