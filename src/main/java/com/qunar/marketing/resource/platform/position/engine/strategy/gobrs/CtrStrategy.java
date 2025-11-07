package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs;

import com.gobrs.async.core.anno.Task;
import com.google.common.base.Splitter;
import com.qunar.marketing.resource.platform.position.demo.ConditionConfig;
import com.qunar.marketing.resource.platform.position.demo.CrowdCondition;
import com.qunar.marketing.resource.platform.position.demo.StrategyInstanceConfig;
import com.qunar.marketing.resource.platform.position.engine.AbstractPositionStrategy;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyResult;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.SPLIT_COMMA;

/**
 * @author xiaokai.lin
 * @date 2024/1/19 15:11
 */
@Slf4j
@Task(value = "ctr")
@StrategyInfo(name = "ctr排序和过滤", code = "ctr", desc = "ctr排序和过滤")
@Deprecated
public class CtrStrategy extends AbstractPositionStrategy {

    @SneakyThrows
    @Override
    protected PositionStrategyResult doExecute(PositionStrategyContext strategyContext) {
        // 获取策略的配置
        Map<Object, StrategyInstanceConfig> taskConfig = strategyContext.getConfigInfo().getTaskConfig();
        StrategyInstanceConfig strategyInstanceConfig = taskConfig.get(this);
        ConditionConfig conditionConfig = strategyInstanceConfig.getConditionConfig();
        // 获取阈值和邮箱
        Double threshold = Double.valueOf(conditionConfig.getValue1());
        String emailSubject = conditionConfig.getValue2();
        List<String> toEmailList = Splitter.on(SPLIT_COMMA).splitToList(emailSubject);
        // 放入策略上下文
        PositionStrategyContext.CtrSortInfo build = PositionStrategyContext.CtrSortInfo.builder()
                .isSort(true)
                .threshold(threshold)
                .subjectList(toEmailList).build();
        strategyContext.getResultInfo().setCtrSortInfo(build);
        return createSuccessResult(strategyContext);
    }
    @Override
    protected String[] getFrontConfigKeyToValueArrConfig() {
        return new String[]{"ctr", "email_list"};
    }

    @Override
    public Collection<? extends CrowdCondition> processCrowdConditionForFrontShow(List<CrowdCondition> values) {
        CrowdCondition crowdCondition = values.get(0);
        List<CrowdCondition> crowdConditions = new ArrayList<>();
        // 阈值策略对象
        CrowdCondition ctrCrowdCondition = new CrowdCondition();
        ctrCrowdCondition.setValue(crowdCondition.getConditionConfig().getValue1());
        ctrCrowdCondition.setCode("ctr");
        ctrCrowdCondition.setConfigKey("ctr");
        ctrCrowdCondition.setName("ctr阀值");
        crowdConditions.add(ctrCrowdCondition);
        // 邮箱策略对象
        CrowdCondition emailCrowdCondition = new CrowdCondition();
        emailCrowdCondition.setValue(crowdCondition.getConditionConfig().getValue2());
        emailCrowdCondition.setCode("ctr");
        emailCrowdCondition.setConfigKey("email_list");
        emailCrowdCondition.setName("邮件列表");
        crowdConditions.add(emailCrowdCondition);
        return crowdConditions;
    }
}
