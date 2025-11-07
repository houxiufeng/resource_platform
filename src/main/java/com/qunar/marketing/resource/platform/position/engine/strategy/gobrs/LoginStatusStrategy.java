package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs;

import com.gobrs.async.core.anno.Task;
import com.qunar.market.exception.ServiceException;
import com.qunar.marketing.resource.platform.common.enums.ErrorEnum;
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
import org.apache.commons.lang.StringUtils;

import java.util.List;
import java.util.Map;

@Task(value = "loginStatus")
@Slf4j
@StrategyInfo(name = "登录状态", code = "loginStatus", desc = "登录状态控制")
//该策略已经合并至StaticParamStrategy
@Deprecated
public class LoginStatusStrategy extends AbstractPositionStrategy {
    public static final String STRATEGY_CODE = "loginStatus";
    public static final String LOGIN = "login";
    public static final String NOT_LOGIN = "notLogin";

    @SneakyThrows
    @Override
    protected PositionStrategyResult doExecute(PositionStrategyContext strategyParam) {
        Map<Object, StrategyInstanceConfig> taskConfig = strategyParam.getConfigInfo().getTaskConfig();;
        StrategyInstanceConfig strategyInstanceConfig = taskConfig.get(this);
        // 和前端约定好了 value1 是否登录 login notLogin
        ConditionConfig conditionConfig = strategyInstanceConfig.getConditionConfig();
        String value1 = conditionConfig.getValue1();
        String userName = strategyParam.getUserRequestContext().getUserName();

        if (LOGIN.equalsIgnoreCase(value1) && StringUtils.isNotBlank(userName)
                || NOT_LOGIN.equalsIgnoreCase(value1) && StringUtils.isBlank(userName)) {
            return createSuccessResult(strategyParam, String.format("配置数据:%s", value1));
        }
        return createFailedResult(strategyParam, String.format("配置数据:%s", value1));
    }

}
