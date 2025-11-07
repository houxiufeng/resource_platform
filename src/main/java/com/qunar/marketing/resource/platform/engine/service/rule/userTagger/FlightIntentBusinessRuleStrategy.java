package com.qunar.marketing.resource.platform.engine.service.rule.userTagger;

import com.gobrs.async.core.anno.Task;
import com.google.common.collect.Sets;
import com.qunar.marketing.resource.platform.common.constants.CommonConstant;
import com.qunar.marketing.resource.platform.common.enums.OperatorEnum;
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
@Task(value = RuleConstant.USER_TAGGER_FLIGHT_INTENT_BIZ)
@StrategyInfo(name = "机票意图业务线策略", code = RuleConstant.USER_TAGGER_FLIGHT_INTENT_BIZ, desc = "机票意图业务线策略")
public class FlightIntentBusinessRuleStrategy extends UserTaggerStrategy {

    @Override
    boolean checkParam(RuleContext ruleContext, RuleConfig ruleConfig) {
        String configPrice = CommonUtils.getConfigParam(ruleConfig, RuleConstant.USER_TAGGER_FLIGHT_INTENT_BIZ_PRICE);
        String configTravelType = CommonUtils.getConfigParam(ruleConfig, RuleConstant.USER_TAGGER_FLIGHT_INTENT_BIZ_TRAVEL_TYPE);
        String configCabinType = CommonUtils.getConfigParam(ruleConfig, RuleConstant.USER_TAGGER_FLIGHT_INTENT_BIZ_CABIN_TYPE);
        //String configAirline = CommonUtils.getConfigParam(ruleConfig, RuleConstant.USER_TAGGER_FLIGHT_INTENT_BIZ_AIRLINE);
        String configVal = CommonUtils.getConfigParam(ruleConfig, RuleConstant.USER_TAGGER_FLIGHT_INTENT_BIZ_VAL);
        return StringUtils.isNotBlank(configVal) && StringUtils.isNotBlank(configCabinType)
                && StringUtils.isNotBlank(configTravelType) && StringUtils.isNotBlank(configPrice);
    }

    @Override
    Pair<Boolean, FailReasonEnum> checkRule(RuleContext ruleContext, RuleConfig ruleConfig, TaggerDataDto taggerDataDto) {
        String configVal = CommonUtils.getConfigParam(ruleConfig, RuleConstant.USER_TAGGER_FLIGHT_INTENT_BIZ_VAL);
        TaggerDataDto.IntentionBiz intentionBiz = taggerDataDto.getIntentionBiz();
        if (Objects.isNull(intentionBiz)) {
            return Pair.of(false, FailReasonEnum.RESULT_FIELDS_MISSING);
        }
        TaggerDataDto.IntentionBiz.FlightVo flight = null;
        if (FLIGHT.equals(configVal)) {
            flight = intentionBiz.getFlight();
        } else if (I_FLIGHT.equals(configVal)) {
            flight = intentionBiz.getIFlight();
        }
        if (Objects.isNull(flight)) {
            return Pair.of(false, FailReasonEnum.RESULT_FIELDS_MISSING);
        }
        // 航司先去掉
        // 航司有等于和不等于两种操作符
        /*String operatorVal = CommonUtils.getConfigOperator(ruleConfig, RuleConstant.USER_TAGGER_FLIGHT_INTENT_BIZ_AIRLINE);
        OperatorEnum operator = OperatorEnum.getByCode(operatorVal);
        if (Objects.isNull(operator)) {
            return false;
        }
        String configAirline = CommonUtils.getConfigParam(ruleConfig, RuleConstant.USER_TAGGER_FLIGHT_INTENT_BIZ_AIRLINE);
        if (!operator.compareVal(configAirline, flight.getAirline())) {
            return false;
        }*/
        // 舱位是包含操作，取交集
        String configCabinType = CommonUtils.getConfigParam(ruleConfig, RuleConstant.USER_TAGGER_FLIGHT_INTENT_BIZ_CABIN_TYPE);
        HashSet<String> cabinSet = Sets.newHashSet(SPLITTER_COMMA.split(configCabinType));
        // 选择了”所有“，可直接通过
        if (!cabinSet.contains(CommonConstant.ALL) && !cabinSet.contains(flight.getCabinType())) {
            return Pair.of(false, FailReasonEnum.FLIGHT_CABIN_TYPE_MISSED);
        }
        // 出行类型是包含操作，取交集
        String configTravelType = CommonUtils.getConfigParam(ruleConfig, RuleConstant.USER_TAGGER_FLIGHT_INTENT_BIZ_TRAVEL_TYPE);
        HashSet<String> travelSet = Sets.newHashSet(SPLITTER_COMMA.split(configTravelType));
        if (!travelSet.contains(CommonConstant.ALL) && !travelSet.contains(flight.getTravelType())) {
            return Pair.of(false, FailReasonEnum.FLIGHT_TRAVEL_TYPE_MISSED);
        }
        // 价格也是包含操作，取交集
        String configPrice = CommonUtils.getConfigParam(ruleConfig, RuleConstant.USER_TAGGER_FLIGHT_INTENT_BIZ_PRICE);
        HashSet<String> priceSet = Sets.newHashSet(SPLITTER_COMMA.split(configPrice));
        if (!priceSet.contains(CommonConstant.ALL) && !priceSet.contains(flight.getPrice())) {
            return Pair.of(false, FailReasonEnum.FLIGHT_PRICE_MISSED);
        }
        return Pair.of(true, null);
    }
}
