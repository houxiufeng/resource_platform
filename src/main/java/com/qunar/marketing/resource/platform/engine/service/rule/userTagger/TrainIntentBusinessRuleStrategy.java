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
import java.util.Objects;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.SPLITTER_COMMA;

/**
 * @author junshen.wang
 */
@Slf4j
@Task(value = RuleConstant.USER_TAGGER_TRAIN_INTENT_BIZ)
@StrategyInfo(name = "火车意图业务线策略", code = RuleConstant.USER_TAGGER_TRAIN_INTENT_BIZ, desc = "火车意图业务线策略")
public class TrainIntentBusinessRuleStrategy extends UserTaggerStrategy {

    @Override
    boolean checkParam(RuleContext ruleContext, RuleConfig ruleConfig) {
        String configVal = CommonUtils.getConfigParam(ruleConfig, RuleConstant.USER_TAGGER_TRAIN_INTENT_BIZ_VAL);
        return StringUtils.isNotBlank(configVal);
    }

    @Override
    Pair<Boolean, FailReasonEnum> checkRule(RuleContext ruleContext, RuleConfig ruleConfig, TaggerDataDto taggerDataDto) {
        String configVal = CommonUtils.getConfigParam(ruleConfig, RuleConstant.USER_TAGGER_TRAIN_INTENT_BIZ_VAL);
        TaggerDataDto.IntentionBiz intentionBiz = taggerDataDto.getIntentionBiz();
        if (Objects.isNull(intentionBiz)) {
            return Pair.of(false, FailReasonEnum.RESULT_FIELDS_MISSING);
        }
        TaggerDataDto.IntentionBiz.TrainVo train = intentionBiz.getTrain();
        if (Objects.isNull(train)) {
            return Pair.of(false, FailReasonEnum.TRAIN_TYPE_MISSED);
        }
        return configVal.equals(train.getBiz()) ? Pair.of(true, null) : Pair.of(false, FailReasonEnum.TRAIN_TYPE_MISSED);
    }
}
