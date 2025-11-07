package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs;

import com.gobrs.async.core.anno.Task;
import com.google.common.collect.ImmutableMap;
import com.qunar.datateam.abtest.cache.ABCacheManager;
import com.qunar.market.util.AbTestUtil;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.enums.DivisionTypeEnum;
import com.qunar.marketing.resource.platform.common.model.Cparam;
import com.qunar.marketing.resource.platform.position.demo.ConditionConfig;
import com.qunar.marketing.resource.platform.position.demo.CrowdCondition;
import com.qunar.marketing.resource.platform.position.demo.StrategyInstanceConfig;
import com.qunar.marketing.resource.platform.position.engine.AbstractPositionStrategy;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyResult;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;

import java.util.*;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.APP_CODE;

@Task(value = "abTest")
@Slf4j
@StrategyInfo(name = "Ab测试", code = "abTest", desc = "Ab测试")
public class AbTestStrategy extends AbstractPositionStrategy {
    public static final String STRATEGY_CODE = "abTest";
    public static final String MOCK_STRATEGY_CODE = "abTest_bucket";

    @SneakyThrows
    @Override
    protected PositionStrategyResult doExecute(PositionStrategyContext strategyParam) {
        // 和前端约定好了 value1 是试验号，value2是桶列表 A,B,C,D
        Map<Object, StrategyInstanceConfig> taskConfig = strategyParam.getConfigInfo().getTaskConfig();
        StrategyInstanceConfig strategyInstanceConfig = taskConfig.get(this);
        ConditionConfig conditionConfig = strategyInstanceConfig.getConditionConfig();
        String experimentNumber = conditionConfig.getValue1();
        String bucketConfig = conditionConfig.getValue2();


        // 获取分流依据
        String divideType = ABCacheManager.getInstance().getDivisionType(experimentNumber);
        // 进行AB
        String value;
        if (DivisionTypeEnum.USER_NAME.getCode().equals(divideType)) {
            value = strategyParam.getUserRequestContext().getUserName();
        } else if (DivisionTypeEnum.OPENID.getCode().equals(divideType)) {
            value = strategyParam.getUserRequestContext().getOpenId();
        } else if (DivisionTypeEnum.APP_GID.getCode().equals(divideType)) {
            value = Optional.ofNullable(strategyParam.getUserRequestContext().getCParam())
                    .map(s -> JsonUtils.fromJson(s, Cparam.class))
                    .map(c -> c.getGid())
                    .orElse(null);
        } else {
            value = strategyParam.getUserRequestContext().getUid();
        }
        String bucket = AbTestUtil.getSlotId(experimentNumber, value, APP_CODE).orElse(StringUtils.EMPTY);
        strategyParam.getResultInfo().setAbTestHits(ImmutableMap.of(experimentNumber, bucket));
        String abTestInfo = String.format("命中桶:%s,分流依据:%s,值:%s,实验号:%s,桶配置:%s", bucket, divideType, value, experimentNumber, bucketConfig);
        if (StringUtils.isNotBlank(bucket) && bucketConfig.contains(bucket)) {
            return createSuccessResult(strategyParam, abTestInfo);
        }
        return createFailedResult(strategyParam, abTestInfo);
    }

    @Override
    protected String[] getFrontConfigKeyToValueArrConfig() {
        return new String[]{"abTest", "abTest_bucket"};
    }

    @Override
    public Collection<? extends CrowdCondition> processCrowdConditionForFrontShow(List<CrowdCondition> values) {

        CrowdCondition crowdCondition = values.get(0);

        List<CrowdCondition> crowdConditions = new ArrayList<>();
        CrowdCondition abTestCrowdCondition = new CrowdCondition();
        abTestCrowdCondition.setValue(crowdCondition.getConditionConfig().getValue1());
        abTestCrowdCondition.setCode("abTest");
        abTestCrowdCondition.setConfigKey("abTest");

        crowdConditions.add(abTestCrowdCondition);

        CrowdCondition abTestBucket = new CrowdCondition();
        abTestBucket.setValue(crowdCondition.getConditionConfig().getValue2());
        abTestBucket.setCode("abTest");
        abTestBucket.setConfigKey("abTest_bucket");

        crowdConditions.add(abTestBucket);

        return crowdConditions;
    }
}
