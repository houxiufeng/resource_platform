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

import java.util.Set;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.SPLITTER_COMMA;

/**
 * @author junshen.wang
 */
@Slf4j
@Task(value = RuleConstant.USER_TAGGER_REQUIREMENT_PHASE)
@StrategyInfo(name = "需求阶段策略", code = RuleConstant.USER_TAGGER_REQUIREMENT_PHASE, desc = "需求阶段策略")
public class RequirePhaseRuleStrategy extends UserTaggerStrategy {

    @Override
    boolean checkParam(RuleContext ruleContext, RuleConfig ruleConfig) {
        String configVal = CommonUtils.getConfigParam(ruleConfig, RuleConstant.USER_TAGGER_REQUIREMENT_PHASE_VAL);
        return StringUtils.isNotBlank(configVal);
    }

    @Override
    Pair<Boolean, FailReasonEnum> checkRule(RuleContext ruleContext, RuleConfig ruleConfig, TaggerDataDto taggerDataDto) {
        String configVal = CommonUtils.getConfigParam(ruleConfig, RuleConstant.USER_TAGGER_REQUIREMENT_PHASE_VAL);
        Set<String> valSet = Sets.newHashSet(SPLITTER_COMMA.splitToList(configVal));
        boolean match = taggerDataDto.getRequirementPhase().stream().anyMatch(valSet::contains);
        return match ? Pair.of(true, null) : Pair.of(false, FailReasonEnum.REQUIREMENT_PHASE_MISSED);
    }
}
