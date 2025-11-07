package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs;

import com.gobrs.async.core.anno.Task;
import com.google.common.collect.Maps;
import com.qunar.marketing.resource.platform.api.invoker.UserIntentionDqInvoker;
import com.qunar.marketing.resource.platform.common.enums.UserHistoryActionTypeEnum;
import com.qunar.marketing.resource.platform.position.demo.ConditionConfig;
import com.qunar.marketing.resource.platform.position.demo.CrowdCondition;
import com.qunar.marketing.resource.platform.position.demo.StrategyInstanceConfig;
import com.qunar.marketing.resource.platform.position.engine.AbstractPositionStrategy;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyResult;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.model.dto.UserIntentionResponse;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.StringUtils;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.SPLITTER_COMMA;

/**
 * 用户行为策略
 *
 * @author huihui.yan
 * @Date 2024/1/22 11:39
 */
@Slf4j
@Task(value = "userHistory")
@StrategyInfo(name = "用户行为对应业务素材", code = "userHistory", desc = "用户行为对应业务素材")
public class UserHistoryStrategy extends AbstractPositionStrategy {

    private static final String USER_HISTORY_CODE = "userHistory";

    private static final String BUSINESS_TYPE = "businessType";

    private static final String DAYS = "days";

    private static final String ACTION_TYPE = "actionType";

    private static final String ALL_BUSINESS_TYPE = "ALL";

    @Resource
    private UserIntentionDqInvoker userIntentionDqInvoker;


    @SneakyThrows
    @Override
    protected PositionStrategyResult doExecute(PositionStrategyContext strategyContext) {
        // 获取策略配置
        PositionStrategyContext.ConfigInfo configInfo = strategyContext.getConfigInfo();
        Map<Object, StrategyInstanceConfig> taskConfig = configInfo.getTaskConfig();
        StrategyInstanceConfig strategyInstanceConfig = taskConfig.get(this);
        ConditionConfig conditionConfig = strategyInstanceConfig.getConditionConfig();
        String businessType = conditionConfig.getValue1();
        String days = conditionConfig.getValue2();
        String actionType = conditionConfig.getValue3();

        // 获取用户信息
        UserRequestContext userRequestContext = strategyContext.getUserRequestContext();

        strategyContext.getResultInfo().setStrategy(this.getClass().getSimpleName());

        //兜底逻辑，配置的全部业务线，优先级要最低
        if (businessType.contains(ALL_BUSINESS_TYPE)) {
            strategyContext.getResultInfo().setIntentionBiz(ALL_BUSINESS_TYPE);
            strategyContext.getResultInfo().setBelongBiz(StringUtils.defaultString(businessType));
            return createSuccessResult(strategyContext);
        }

        String userLatestBusinessType = queryLastBusinessType(userRequestContext, Long.parseLong(days), SPLITTER_COMMA.splitToList(actionType));
        List<String> businessTypeList = SPLITTER_COMMA.splitToList(businessType);
        String msg = String.format("用户最近业务类型=%s,配置业务类型=%s,天数=%s,行为类型=%s", userLatestBusinessType, businessType, days, actionType);
        if (businessTypeList.contains(userLatestBusinessType)) {
            strategyContext.getResultInfo().setIntentionBiz(StringUtils.defaultString(userLatestBusinessType));
            strategyContext.getResultInfo().setBelongBiz(StringUtils.defaultString(businessType));
            return createSuccessResult(strategyContext, msg);
        }
        return createFailedResult(strategyContext, msg);
    }

    @Override
    protected String[] getFrontConfigKeyToValueArrConfig() {
        return new String[]{BUSINESS_TYPE, DAYS, ACTION_TYPE};
    }

    @Override
    public String checkMngParam(List<CrowdCondition> crowdConditionList) {

        Map<String, CrowdCondition> conditionMap = crowdConditionList.stream().collect(Collectors.toMap(CrowdCondition::getConfigKey, crowdCondition -> crowdCondition));
        if (MapUtils.isEmpty(conditionMap)) {
            return null;
        }

        CrowdCondition businessTypeCondition = conditionMap.get(BUSINESS_TYPE);
        if (businessTypeCondition == null || businessTypeCondition.getValue() == null) {
            return "code:" + USER_HISTORY_CODE + " configKey:" + BUSINESS_TYPE + " 值不能为空";
        }

        CrowdCondition daysCondition = conditionMap.get(DAYS);
        if (daysCondition == null || daysCondition.getValue() == null) {
            return "code:" + USER_HISTORY_CODE + " configKey:" + DAYS + " 值不能为空";
        }

        CrowdCondition actionTypeCondition = conditionMap.get(ACTION_TYPE);
        if (actionTypeCondition == null || actionTypeCondition.getValue() == null) {
            return "code:" + USER_HISTORY_CODE + " configKey:" + ACTION_TYPE + " 值不能为空";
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
        tagCodeCondition.setCode(USER_HISTORY_CODE);
        tagCodeCondition.setName("所属业务");
        tagCodeCondition.setConfigKey(BUSINESS_TYPE);
        crowdConditions.add(tagCodeCondition);
        // 标签主键
        CrowdCondition tagUniqueCondition = new CrowdCondition();
        tagUniqueCondition.setValue(crowdCondition.getConditionConfig().getValue2());
        tagUniqueCondition.setCode(USER_HISTORY_CODE);
        tagUniqueCondition.setName("行为天数");
        tagUniqueCondition.setConfigKey(DAYS);
        crowdConditions.add(tagUniqueCondition);
        // 匹配值
        CrowdCondition tagMatchCondition = new CrowdCondition();
        tagMatchCondition.setValue(crowdCondition.getConditionConfig().getValue3());
        tagMatchCondition.setCode(USER_HISTORY_CODE);
        tagMatchCondition.setName("用户行为");
        tagMatchCondition.setConfigKey(ACTION_TYPE);
        crowdConditions.add(tagMatchCondition);
        return crowdConditions;
    }

    /**
     * 获取用户最后一次的业务类型
     *
     * @param userRequestContext 参数
     * @param days               行为天数
     * @param userActionTypeList 参数
     * @return 业务类型
     */
    private String queryLastBusinessType(UserRequestContext userRequestContext, long days, List<String> userActionTypeList) {

        Map<String, Long> userHistoryActionTypeMap = Maps.newHashMap();
        userActionTypeList.forEach(actionType -> {
            UserHistoryActionTypeEnum userHistoryActionTypeEnum = UserHistoryActionTypeEnum.getEnumByName(actionType);
            if (userHistoryActionTypeEnum == null) {
                return;
            }
            userHistoryActionTypeMap.put(userHistoryActionTypeEnum.name(), days);
        });

        UserIntentionResponse.UserIntention userIntention = userIntentionDqInvoker.getUserIntention(userRequestContext, userHistoryActionTypeMap);
        if (userIntention == null || StringUtils.isBlank(userIntention.getIntentionBiz())) {
            return null;
        }
        return userIntention.getIntentionBiz();
    }

}
