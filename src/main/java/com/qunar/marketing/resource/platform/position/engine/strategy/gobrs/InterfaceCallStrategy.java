package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs;

import com.gobrs.async.core.anno.Task;
import com.qunar.marketing.resource.platform.common.invoker.InterfaceCallInvoker;
import com.qunar.marketing.resource.platform.position.demo.ConditionConfig;
import com.qunar.marketing.resource.platform.position.demo.CrowdCondition;
import com.qunar.marketing.resource.platform.position.demo.StrategyInstanceConfig;
import com.qunar.marketing.resource.platform.position.engine.AbstractPositionStrategy;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyResult;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import lombok.extern.slf4j.Slf4j;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 接口调用策略
 * @author xiaokai.lin
 * @date 2024/3/11 20:29
 */
@Slf4j
@Task(value = "interfaceCall")
@StrategyInfo(name = "接口调用", code = "interfaceCall", desc = "接口调用")
public class InterfaceCallStrategy extends AbstractPositionStrategy {

    @Resource
    private InterfaceCallInvoker interfaceCallInvoker;

    private static final String CODE = "interfaceCall";

    private static final String URL = "interfaceUrl";

    private static final String MARK = "activityMark";

    @Override
    protected PositionStrategyResult doExecute(PositionStrategyContext strategyContext) {
        // 获取上下文信息
        PositionStrategyContext.ConfigInfo configInfo = strategyContext.getConfigInfo();
        Map<Object, StrategyInstanceConfig> taskConfig = configInfo.getTaskConfig();
        StrategyInstanceConfig strategyInstanceConfig = taskConfig.get(this);
        // 获取配置信息
        ConditionConfig conditionConfig = strategyInstanceConfig.getConditionConfig();
        String url = conditionConfig.getValue1();
        String mark = conditionConfig.getValue2();
        // 获取用户信息
        UserRequestContext userRequestContext = strategyContext.getUserRequestContext();
        String userName = userRequestContext.getUserName();
        // 调用外部接口
        Object result = interfaceCallInvoker.call(url, userName, mark, userRequestContext);
        if (result != null && result instanceof Boolean) {
            if (Boolean.TRUE.equals(result)) {
                return createSuccessResult(strategyContext);
            }
        }
        if (result != null && result instanceof String && result.toString().trim().length() > 0) {
            strategyContext.getResultInfo().setInterfaceCallResult(result.toString());
            return createSuccessResult(strategyContext);
        }
        return createFailedResult(strategyContext);
    }

    @Override
    protected String[] getFrontConfigKeyToValueArrConfig() {
        return new String[]{URL, MARK};
    }

    @Override
    public Collection<? extends CrowdCondition> processCrowdConditionForFrontShow(List<CrowdCondition> values) {
        CrowdCondition crowdCondition = values.get(0);
        List<CrowdCondition> crowdConditions = new ArrayList<>();
        // 接口url
        CrowdCondition tagCodeCondition = new CrowdCondition();
        tagCodeCondition.setValue(crowdCondition.getConditionConfig().getValue1());
        tagCodeCondition.setCode(CODE);
        tagCodeCondition.setName("接口url");
        tagCodeCondition.setConfigKey(URL);
        crowdConditions.add(tagCodeCondition);
        // 活动标识
        CrowdCondition tagUniqueCondition = new CrowdCondition();
        tagUniqueCondition.setValue(crowdCondition.getConditionConfig().getValue2());
        tagUniqueCondition.setCode(CODE);
        tagUniqueCondition.setName("活动标识");
        tagUniqueCondition.setConfigKey(MARK);
        crowdConditions.add(tagUniqueCondition);
        return crowdConditions;
    }
}
