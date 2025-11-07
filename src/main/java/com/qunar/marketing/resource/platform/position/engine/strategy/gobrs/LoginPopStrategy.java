package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs;

import com.gobrs.async.core.anno.Task;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.support.RedisManager;
import com.qunar.marketing.resource.platform.position.demo.ConditionConfig;
import com.qunar.marketing.resource.platform.position.demo.CrowdCondition;
import com.qunar.marketing.resource.platform.position.demo.StrategyInstanceConfig;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.engine.AbstractPositionStrategy;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyResult;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static com.qunar.marketing.resource.platform.common.constants.RedisConstant.MATERIAL_FREQ_LIMIT_KEY;
import static com.qunar.marketing.resource.platform.common.constants.RedisConstant.MATERIAL_THRESHOLD_KEY;

/**
 * 登录弹窗策略
 * @author xiaokai.lin
 * @date 2024/3/1 10:29
 */
@Slf4j
@Task(value = "loginPop")
@StrategyInfo(name = "登录弹窗策略", code = "loginPop", desc = "登录弹窗策略")
public class LoginPopStrategy extends AbstractPositionStrategy {

    @Resource
    private RedisManager redisManager;

    private static final String CODE = "loginPop";

    private static final String IMAGE_URL = "imageUrl";

    @Override
    protected PositionStrategyResult doExecute(PositionStrategyContext strategyContext) {
        // 获取配置信息
        PositionStrategyContext.ConfigInfo configInfo = strategyContext.getConfigInfo();
        PositionStrategyContext.ResultInfo resultInfo = strategyContext.getResultInfo();
        Map<Object, StrategyInstanceConfig> taskConfig = configInfo.getTaskConfig();
        StrategyInstanceConfig strategyInstanceConfig = taskConfig.get(this);
        ConditionConfig conditionConfig = strategyInstanceConfig.getConditionConfig();
        String imageUrl = conditionConfig.getValue1();
        // 获取登录信息
        PromoteActivityStrategyHistoryDomain promoteActivityStrategyHistory = configInfo.getPromoteActivityStrategyHistoryDomain();
        UserRequestContext userRequestContext = strategyContext.getUserRequestContext();
        String userId = userRequestContext.getDiversionIdentification();
        String userName = userRequestContext.getUserName();
        Long id = promoteActivityStrategyHistory.getId();
        // 判断弹窗频次
        String count = redisManager.get(String.format(MATERIAL_FREQ_LIMIT_KEY, userId, id));
        String threshold = redisManager.get(String.format(MATERIAL_THRESHOLD_KEY, userId, id));
        if (StringUtils.isNotBlank(count) && StringUtils.isNotBlank(threshold) && Integer.parseInt(count) >= Integer.parseInt(threshold)) {
            return createFailedResult(strategyContext);
        }
        // 用户已登录，策略校验失败
        if (StringUtils.isNotBlank(userName)) {
            return createFailedResult(strategyContext);
        }
        // 用户未登录，弹登录弹窗
        ArrayList<Map<String, String>> list = Lists.newArrayList();
        list.add(ImmutableMap.of("imageUrl", imageUrl));
        promoteActivityStrategyHistory.setContentConfig(JsonUtils.toJson(list));
        promoteActivityStrategyHistory.setStaticType("singleGraph");
        resultInfo.setIsLoginPop(true);
        return createSuccessResult(strategyContext);
    }

    @Override
    protected String[] getFrontConfigKeyToValueArrConfig() {
        return new String[]{IMAGE_URL};
    }

    @Override
    public Collection<? extends CrowdCondition> processCrowdConditionForFrontShow(List<CrowdCondition> values) {
        CrowdCondition crowdCondition = values.get(0);
        List<CrowdCondition> crowdConditions = new ArrayList<>();
        // 登录弹窗图片url
        CrowdCondition tagCodeCondition = new CrowdCondition();
        tagCodeCondition.setValue(crowdCondition.getConditionConfig().getValue1());
        tagCodeCondition.setCode(CODE);
        tagCodeCondition.setName("图片url");
        tagCodeCondition.setConfigKey(IMAGE_URL);
        crowdConditions.add(tagCodeCondition);
        return crowdConditions;
    }
}
