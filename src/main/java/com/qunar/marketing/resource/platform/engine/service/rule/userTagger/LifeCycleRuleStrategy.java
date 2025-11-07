package com.qunar.marketing.resource.platform.engine.service.rule.userTagger;

import com.gobrs.async.core.anno.Task;
import com.google.common.collect.Sets;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.engine.constants.RuleConstant;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.RuleConfig;
import com.qunar.marketing.resource.platform.engine.model.RuleContext;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.model.dto.TaggerDataDto;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.apache.commons.lang3.tuple.Pair;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.SPLITTER_COMMA;

/**
 * @author junshen.wang
 */
@Slf4j
@Task(value = RuleConstant.USER_TAGGER_LIFT_CYCLE)
@StrategyInfo(name = "生命周期策略", code = RuleConstant.USER_TAGGER_LIFT_CYCLE, desc = "生命周期策略")
public class LifeCycleRuleStrategy extends UserTaggerStrategy {

    @Override
    boolean checkParam(RuleContext ruleContext, RuleConfig ruleConfig) {
        String configType = CommonUtils.getConfigParam(ruleConfig, RuleConstant.USER_TAGGER_LIFE_CYCLE_TYPE);
        String configVal = CommonUtils.getConfigParam(ruleConfig, RuleConstant.USER_TAGGER_LIFE_CYCLE_VAL);
        return StringUtils.isNotBlank(configType) && StringUtils.isNotBlank(configVal);
    }

    @Override
    Pair<Boolean, FailReasonEnum> checkRule(RuleContext ruleContext, RuleConfig ruleConfig, TaggerDataDto taggerDataDto) {
        String configType = CommonUtils.getConfigParam(ruleConfig, RuleConstant.USER_TAGGER_LIFE_CYCLE_TYPE);
        String configVal = CommonUtils.getConfigParam(ruleConfig, RuleConstant.USER_TAGGER_LIFE_CYCLE_VAL);
        Set<String> valSet = Sets.newHashSet(SPLITTER_COMMA.splitToList(configVal));
        // 判断用户数据是否匹配配置规则
        for (TaggerDataDto.LifeCycle cycle : taggerDataDto.getLifeCycle()) {
            if (configType.equals(cycle.getType())) {
                boolean anyMatch = cycle.getValues().stream().anyMatch(valSet::contains);
                if (anyMatch) {
                    return Pair.of(true, null);
                }
            }
        }
        return Pair.of(false, FailReasonEnum.LIFE_CYCLE_MISSED);
    }
}
