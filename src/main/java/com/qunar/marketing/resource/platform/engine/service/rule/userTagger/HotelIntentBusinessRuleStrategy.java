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
import java.util.Objects;
import java.util.Set;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.SPLITTER_COMMA;

/**
 * @author junshen.wang
 */
@Slf4j
@Task(value = RuleConstant.USER_TAGGER_HOTEL_INTENT_BIZ)
@StrategyInfo(name = "酒店意图业务线策略", code = RuleConstant.USER_TAGGER_HOTEL_INTENT_BIZ, desc = "酒店意图业务线策略")
public class HotelIntentBusinessRuleStrategy extends UserTaggerStrategy {

    @Override
    boolean checkParam(RuleContext ruleContext, RuleConfig ruleConfig) {
        String configVal = CommonUtils.getConfigParam(ruleConfig, RuleConstant.USER_TAGGER_HOTEL_INTENT_BIZ_VAL);
        String configStar = CommonUtils.getConfigParam(ruleConfig, RuleConstant.USER_TAGGER_HOTEL_INTENT_BIZ_STAR);
        return StringUtils.isNotBlank(configVal) && StringUtils.isNotBlank(configStar);
    }

    @Override
    Pair<Boolean, FailReasonEnum> checkRule(RuleContext ruleContext, RuleConfig ruleConfig, TaggerDataDto taggerDataDto) {
        String configVal = CommonUtils.getConfigParam(ruleConfig, RuleConstant.USER_TAGGER_HOTEL_INTENT_BIZ_VAL);
        String configStar = CommonUtils.getConfigParam(ruleConfig, RuleConstant.USER_TAGGER_HOTEL_INTENT_BIZ_STAR);
        TaggerDataDto.IntentionBiz intentionBiz = taggerDataDto.getIntentionBiz();
        if (Objects.isNull(intentionBiz)) {
            return Pair.of(false, FailReasonEnum.RESULT_FIELDS_MISSING);
        }
        TaggerDataDto.IntentionBiz.HotelVo hotelVo = null;
        if (HOTEL.equals(configVal)) {
            hotelVo = intentionBiz.getHotel();
        } else if (I_HOTEL.equals(configVal)) {
            hotelVo = intentionBiz.getIHotel();
        }
        if (Objects.isNull(hotelVo)) {
            return Pair.of(false, FailReasonEnum.RESULT_FIELDS_MISSING);
        }
        HashSet<String> starSet = Sets.newHashSet(SPLITTER_COMMA.split(configStar));
        boolean match = hotelVo.getStars().stream().anyMatch(starSet::contains);
        if (!match) {
            return Pair.of(false, FailReasonEnum.HOTEL_STAR_MISSED);
        }
        return Pair.of(true, null);
    }
}
