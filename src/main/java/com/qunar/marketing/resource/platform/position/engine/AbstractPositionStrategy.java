package com.qunar.marketing.resource.platform.position.engine;

import com.gobrs.async.core.TaskSupport;
import com.google.common.collect.Lists;
import com.qunar.marketing.resource.platform.position.demo.ConditionConfig;
import com.qunar.marketing.resource.platform.position.demo.CrowdCondition;
import com.qunar.marketing.resource.platform.position.demo.StrategyInstanceConfig;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityHistoryDomain;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyResult;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang.StringUtils;
import org.springframework.beans.factory.BeanNameAware;
import org.springframework.beans.factory.InitializingBean;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

import static com.qunar.marketing.resource.platform.position.service.WhiteUserService.whiteUserJumpStrategy;

/**
 * 资源位策略抽象类
 */
@Slf4j
public abstract class AbstractPositionStrategy extends AbstractBizStrategy<PositionStrategyContext, PositionStrategyResult> implements InitializingBean, BeanNameAware {

    private static final String BIZ_SUCCESS_RESULT = "success";

    private String beanName;


    @Override
    public void setBeanName(String s) {
        this.beanName = s;
    }

    @Override
    public boolean necessary(PositionStrategyContext positionStrategyContext, TaskSupport support) {
        support.getResultMap().remove(this.getClass());
        return this.preStrategySuccess(positionStrategyContext);
    }

    private void setProcessResultSuccess(PositionStrategyContext context, String... detailInfo) {
        log.info("[策略通过]:" + buildMsg(context, detailInfo));
        context.getResultInfo().getPreBeansResult().put(this.beanName, BIZ_SUCCESS_RESULT);
    }


    protected PositionStrategyResult createSuccessResult(PositionStrategyContext strategyContext, String... detailInfo) {
        setProcessResultSuccess(strategyContext, detailInfo);
        PositionStrategyResult result = new PositionStrategyResult();
        result.setResult(true);
        result.setExecSuccess(true);
        return result;
    }

    protected PositionStrategyResult createFailedResult(PositionStrategyContext context, String... failReason) {
        UserRequestContext userRequestContext = context.getUserRequestContext();
        if (userRequestContext.isWhiteUser() && whiteUserJumpStrategy.contains(this.beanName)) {
            return createSuccessResult(context, "白名单跳过策略, 策略名:{}", this.beanName);
        }
        log.info("[策略未通过]:" + buildMsg(context, failReason));
        PositionStrategyResult result = new PositionStrategyResult();
        result.setResult(false);
        result.setExecSuccess(false);
        return result;
    }

    protected PositionStrategyResult createActionResult(PositionStrategyContext strategyContext, String... detailInfo) {
        log.info("[执行动作]:" + buildMsg(strategyContext, detailInfo));
        strategyContext.getResultInfo().getPreBeansResult().put(this.beanName, BIZ_SUCCESS_RESULT);
        PositionStrategyResult result = new PositionStrategyResult();
        result.setResult(true);
        result.setExecSuccess(true);
        return result;
    }

    private String buildMsg(PositionStrategyContext context, String... msg) {
        PromoteActivityHistoryDomain activityHistory = context.getConfigInfo().getPromoteActivityHistoryDomain();
        String contextInfo = String.format("[%s]资源位[%s]活动[%s]版本[%s]策略[%s]用户[%s]", this.beanName, activityHistory.getResourceCode(), activityHistory.getCode(), activityHistory.getVersion(),
                context.getConfigInfo().getPromoteActivityStrategyHistoryDomain().getId(), context.getUserRequestContext().getUserName());

        if (msg != null && msg.length > 0) {
            contextInfo += "->" + Arrays.stream(msg).collect(Collectors.joining(","));
        }
        return contextInfo;
    }

    public List<CrowdCondition> processCrowdConditionForMng(List<CrowdCondition> values) {
        String[] keyToValueMapStringMap = getFrontConfigKeyToValueArrConfig();

        CrowdCondition crowdCondition = values.get(0);
        if (values.size() == 1) {
            if (keyToValueMapStringMap == null || keyToValueMapStringMap.length==0) {
                ConditionConfig conditionConfig = new ConditionConfig();
                conditionConfig.setValue1(crowdCondition.getValue());
                crowdCondition.setConditionConfig(conditionConfig);
                return Lists.newArrayList(crowdCondition);
            } else {
                //查询在第几个位置
                int index = Arrays.asList(keyToValueMapStringMap).indexOf(crowdCondition.getConfigKey());
                ConditionConfig conditionConfig = new ConditionConfig();
                if (index == 0) {
                    conditionConfig.setValue1(crowdCondition.getValue());
                }else if(index==1){
                    conditionConfig.setValue2(crowdCondition.getValue());
                }else if(index==2){
                    conditionConfig.setValue3(crowdCondition.getValue());
                }
                crowdCondition.setConditionConfig(conditionConfig);
                return Lists.newArrayList(crowdCondition);
            }
        }

        ConditionConfig conditionConfig = new ConditionConfig();
        CrowdCondition oneCondition = values.stream().filter(value -> value.getConfigKey().equals(keyToValueMapStringMap[0])).findFirst().orElse(null);
        conditionConfig.setValue1(oneCondition == null ? null : oneCondition.getValue());

        if (keyToValueMapStringMap.length >= 2) {
            CrowdCondition secondCondition = values.stream().filter(value -> value.getConfigKey().equals(keyToValueMapStringMap[1])).findFirst().orElse(null);
            conditionConfig.setValue2(secondCondition == null ? null : secondCondition.getValue());
        }

        if (keyToValueMapStringMap.length >= 3) {
            CrowdCondition thirdCondition = values.stream().filter(value -> value.getConfigKey().equals(keyToValueMapStringMap[2])).findFirst().orElse(null);
            conditionConfig.setValue3(thirdCondition == null ? null : thirdCondition.getValue());
        }
        crowdCondition.setConditionConfig(conditionConfig);
        return Lists.newArrayList(crowdCondition);
    }

    protected String[] getFrontConfigKeyToValueArrConfig() {
        return null;
    }

    public String checkMngParam(List<CrowdCondition> crowdConditionList) {
        for (CrowdCondition crowdCondition : crowdConditionList) {
            if (StringUtils.isBlank(crowdCondition.getValue())) {
                return "code:" + crowdCondition.getCode() + " configKey:" + crowdCondition.getConfigKey() + " 值不能为空";
            }
        }
        return null;
    }


    @Override
    public void afterPropertiesSet() throws Exception {
        StrategyContainer.registerCrowdStrategy(this);
    }

    public Collection<? extends CrowdCondition> processCrowdConditionForFrontShow(List<CrowdCondition> values) {
        CrowdCondition crowdCondition = values.get(0);
        crowdCondition.setValue(crowdCondition.getConditionConfig().getValue1());
        return Lists.newArrayList(crowdCondition);
    }

    /**
     * 前置策略是否OK
     */
    protected boolean preStrategySuccess(PositionStrategyContext strategyParam) {
        StrategyInstanceConfig instanceConfig = strategyParam.getConfigInfo().getTaskConfig().get(this);

        // 策略开始节点，没有前置节点，直接返回true
        if (CollectionUtils.isEmpty(instanceConfig.getBeanNames())) {
            return true;
        }
        // 否则的话只要有一个是true，就返回true
        boolean resultBoolean = false;

        for (String beanName : instanceConfig.getBeanNames()) {
            Object preNodeResult = strategyParam.getResultInfo().getPreBeansResult().get(beanName);
            if (preNodeResult != null) {
                resultBoolean = true;
            }
        }
        return resultBoolean;
    }
}
