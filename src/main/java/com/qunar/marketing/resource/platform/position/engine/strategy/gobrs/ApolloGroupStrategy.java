package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs;

import com.gobrs.async.core.anno.Task;
import com.qunar.marketing.resource.platform.api.invoker.ApolloGroupDqInvoker;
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
 * Apollo分组策略
 * @author xiaokai.lin
 * @date 2025/1/2 11:41
 */
@Slf4j
@Task(value = "apolloGroup")
@StrategyInfo(name = "Apollo分组", code = "apolloGroup", desc = "Apollo分组")
public class ApolloGroupStrategy extends AbstractPositionStrategy {

    private final static String LOG_FORMAT = "groupName=%s,un=%s";

    private final static String APOLLO_GROUP = "apolloGroup";

    public final static String GROUP_NAME = "groupName";

    @Resource
    private ApolloGroupDqInvoker apolloGroupDqInvoker;

    @Override
    protected PositionStrategyResult doExecute(PositionStrategyContext strategyContext) {
        // 获取策略配置
        PositionStrategyContext.ConfigInfo configInfo = strategyContext.getConfigInfo();
        Map<Object, StrategyInstanceConfig> taskConfig = configInfo.getTaskConfig();
        StrategyInstanceConfig strategyInstanceConfig = taskConfig.get(this);
        ConditionConfig conditionConfig = strategyInstanceConfig.getConditionConfig();
        String groupName = conditionConfig.getValue1();
        // 查询Apollo分组
        UserRequestContext userRequestContext = strategyContext.getUserRequestContext();
        String userName = userRequestContext.getUserName();
        Boolean hitRes = apolloGroupDqInvoker.hitApolloGroup(userName, groupName);
        return hitRes == Boolean.TRUE ?
                createSuccessResult(strategyContext, String.format(LOG_FORMAT, groupName, userName)) :
                createFailedResult(strategyContext, String.format(LOG_FORMAT, groupName, userName));
    }

    @Override
    public String checkMngParam(List<CrowdCondition> crowdConditionList) {
        CrowdCondition tagCodeCondition = crowdConditionList.stream().filter(crowdCondition ->
                crowdCondition.getConfigKey().equals(GROUP_NAME)).findFirst().orElse(null);
        if (tagCodeCondition == null || tagCodeCondition.getValue() == null) {
            return "code:" + APOLLO_GROUP + " configKey:" + GROUP_NAME + " 值不能为空";
        }
        return null;
    }

    @Override
    public Collection<? extends CrowdCondition> processCrowdConditionForFrontShow(List<CrowdCondition> values) {
        CrowdCondition crowdCondition = values.get(0);
        List<CrowdCondition> crowdConditions = new ArrayList<>();
        // 标签编码
        CrowdCondition tagCodeCondition = new CrowdCondition();
        tagCodeCondition.setValue(crowdCondition.getConditionConfig().getValue1());
        tagCodeCondition.setCode(APOLLO_GROUP);
        tagCodeCondition.setName("阿波罗分组名");
        tagCodeCondition.setConfigKey(GROUP_NAME);
        crowdConditions.add(tagCodeCondition);
        return crowdConditions;
    }
}
