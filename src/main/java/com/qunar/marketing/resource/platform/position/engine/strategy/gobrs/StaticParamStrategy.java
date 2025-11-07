package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs;

import com.gobrs.async.core.anno.Task;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.marketing.resource.platform.position.config.StaticParamStrategyConfig;
import com.qunar.marketing.resource.platform.position.demo.ConditionConfig;
import com.qunar.marketing.resource.platform.position.demo.CrowdCondition;
import com.qunar.marketing.resource.platform.position.demo.StrategyInstanceConfig;
import com.qunar.marketing.resource.platform.position.engine.AbstractPositionStrategy;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.engine.strategy.gobrs.staticParam.StaticStrategy;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyResult;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.MapUtils;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * 静态参数策略
 * @author xiaokai.lin
 * @date 2024/2/2 16:24
 */
@Slf4j
@Task(value = "staticCode")
@StrategyInfo(name = "静态参数", code = "staticCode", desc = "静态参数")
public class StaticParamStrategy extends AbstractPositionStrategy {

    private static final String STATIC_PARAM = "staticCode";

    private static final String STATIC_KEY = "staticKey";

    private static final String STATIC_VAL = "staticValue";

    @Autowired
    private Map<String, StaticStrategy> staticStrategyMap;

    @Override
    protected PositionStrategyResult doExecute(PositionStrategyContext strategyContext) {
        // 获取策略配置
        PositionStrategyContext.ConfigInfo configInfo = strategyContext.getConfigInfo();
        Map<Object, StrategyInstanceConfig> taskConfig = configInfo.getTaskConfig();
        StrategyInstanceConfig strategyInstanceConfig = taskConfig.get(this);
        ConditionConfig conditionConfig = strategyInstanceConfig.getConditionConfig();
        String staticKey = conditionConfig.getValue1();
        String staticVal = conditionConfig.getValue2();
        // 获取参数枚举
        StaticParamStrategyConfig.StaticParamStrategyData staticParamStrategy = StaticParamStrategyConfig.getStaticParamStrategy(staticKey);
        if (staticParamStrategy == null) {
            QMonitor.recordOne("staticParamStrategy_not_found");
            return createFailedResult(strategyContext, String.format("staticKey=%s, staticVal=%s,", staticKey, staticVal));
        }
        StaticStrategy staticStrategy = staticStrategyMap.get(staticParamStrategy.getStrategyService());
        if (staticStrategy == null) {
            QMonitor.recordOne("staticStrategy_implement_not_found");
            return createFailedResult(strategyContext, String.format("staticKey=%s, staticVal=%s, strategyService=%s", staticKey, staticVal, staticParamStrategy.getStrategyService()));
        }
        // 参数静态校验
        UserRequestContext userRequestContext = strategyContext.getUserRequestContext();
        boolean canPass = staticStrategy.checkParam(userRequestContext, staticParamStrategy.getFieldName(), staticVal);
        if (canPass) {
            return createSuccessResult(strategyContext, String.format("staticKey=%s, staticVal=%s,", staticKey, staticVal));
        }
        return createFailedResult(strategyContext, String.format("staticKey=%s, staticVal=%s,", staticKey, staticVal));
    }

    @Override
    protected String[] getFrontConfigKeyToValueArrConfig() {
        return new String[]{STATIC_KEY, STATIC_VAL};
    }

    @Override
    public Collection<? extends CrowdCondition> processCrowdConditionForFrontShow(List<CrowdCondition> values) {
        CrowdCondition crowdCondition = values.get(0);
        List<CrowdCondition> crowdConditions = new ArrayList<>();
        // 静态字段key
        CrowdCondition tagCodeCondition = new CrowdCondition();
        tagCodeCondition.setValue(crowdCondition.getConditionConfig().getValue1());
        tagCodeCondition.setCode(STATIC_PARAM);
        tagCodeCondition.setName("静态参数key");
        tagCodeCondition.setConfigKey(STATIC_KEY);
        crowdConditions.add(tagCodeCondition);
        // 静态字段key
        CrowdCondition tagUniqueCondition = new CrowdCondition();
        tagUniqueCondition.setValue(crowdCondition.getConditionConfig().getValue2());
        tagUniqueCondition.setCode(STATIC_PARAM);
        tagUniqueCondition.setName("静态参数value");
        tagUniqueCondition.setConfigKey(STATIC_VAL);
        crowdConditions.add(tagUniqueCondition);
        return crowdConditions;
    }
}
