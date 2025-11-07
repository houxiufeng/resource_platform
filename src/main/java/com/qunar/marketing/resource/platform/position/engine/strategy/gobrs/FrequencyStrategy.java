package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs;

import com.gobrs.async.core.anno.Task;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.marketing.resource.platform.common.support.RedisManager;
import com.qunar.marketing.resource.platform.position.demo.ConditionConfig;
import com.qunar.marketing.resource.platform.position.demo.CrowdCondition;
import com.qunar.marketing.resource.platform.position.demo.StrategyInstanceConfig;
import com.qunar.marketing.resource.platform.position.engine.AbstractPositionStrategy;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyResult;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.enums.FreqTypeEnum;
import com.qunar.marketing.resource.platform.position.service.FrequencyService;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static com.qunar.marketing.resource.platform.common.constants.RedisConstant.MATERIAL_FREQ_LIMIT_KEY;

@Task(value = "frequency")
@Slf4j
@StrategyInfo(name = "频率控制", code = "frequency", desc = "频率控制")
public class FrequencyStrategy extends AbstractPositionStrategy {

    @Resource
    private FrequencyService frequencyService;

    @Resource
    private RedisManager redisManager;


    @SneakyThrows
    @Override
    protected PositionStrategyResult doExecute(PositionStrategyContext strategyParam) {
        // 获取上下文信息
        PositionStrategyContext.ConfigInfo configInfo = strategyParam.getConfigInfo();
        PositionStrategyContext.ResultInfo resultInfo = strategyParam.getResultInfo();
        Map<Object, StrategyInstanceConfig> taskConfig = configInfo.getTaskConfig();
        StrategyInstanceConfig strategyInstanceConfig = taskConfig.get(this);
        // value1是几天，value2是几次
        ConditionConfig conditionConfig = strategyInstanceConfig.getConditionConfig();
        int day = Integer.parseInt(conditionConfig.getValue1());
        int times = Integer.parseInt(conditionConfig.getValue2());
        PositionStrategyContext.FreqInfo freqInfo = PositionStrategyContext.FreqInfo
                .builder().materialFreqDay(day).materialFreqTimes(times).freqType(FreqTypeEnum.ORIGINAL_POP).build();
        resultInfo.setFreqInfo(freqInfo);
        // 获取用户信息
        UserRequestContext userRequestContext = strategyParam.getUserRequestContext();
        String userId = userRequestContext.getDiversionIdentification();
        // 是否超过频控
        Long id = configInfo.getPromoteActivityStrategyHistoryDomain().getId();
        String freqKey = String.format(MATERIAL_FREQ_LIMIT_KEY, userId, id);

        // 原弹窗 已超过次数
        if (redisManager.exists(freqKey) && Integer.parseInt(redisManager.get(freqKey)) >= times) {

            // 判断能否出 新弹窗
            boolean isNewPop = frequencyService.canNewPop(userId, id, strategyParam);
            QMonitor.recordOne("frequency_strategy_new_pop_" + isNewPop);
            // 出 新弹窗
            if (isNewPop) {
                freqInfo.setFreqType(FreqTypeEnum.NEW_USER_POP);
                return createSuccessResult(strategyParam);
            }

            // 原弹窗、新弹窗 都已经超过次数
            return createFailedResult(strategyParam);
        }

        // 原弹窗 未超过次数，继续出 原弹窗
        return createSuccessResult(strategyParam);
    }

    @Override
    public Collection<? extends CrowdCondition> processCrowdConditionForFrontShow(List<CrowdCondition> values) {
        CrowdCondition crowdCondition = values.get(0);

        List<CrowdCondition> crowdConditions = new ArrayList<>();
        CrowdCondition abTestCrowdCondition = new CrowdCondition();
        abTestCrowdCondition.setValue(crowdCondition.getConditionConfig().getValue1());
        abTestCrowdCondition.setCode("frequency");
        abTestCrowdCondition.setConfigKey("frequency");

        crowdConditions.add(abTestCrowdCondition);

        CrowdCondition abTestBucket = new CrowdCondition();
        abTestBucket.setValue(crowdCondition.getConditionConfig().getValue2());
        abTestBucket.setCode("frequency");
        abTestBucket.setConfigKey("frequency_times");

        crowdConditions.add(abTestBucket);

        return crowdConditions;

    }

    @Override
    protected String[] getFrontConfigKeyToValueArrConfig() {
        return new String[]{"frequency", "frequency_times"};
    }
}
