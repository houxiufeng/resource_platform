package com.qunar.marketing.resource.platform.engine.service.rule.userTagger;

import com.gobrs.async.core.anno.Task;
import com.google.common.collect.Sets;
import com.qunar.flight.qmonitor.QMonitor;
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

import java.util.Objects;
import java.util.Set;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.SPLITTER_COMMA;

/**
 * @author junshen.wang
 */
@Slf4j
@Task(value = RuleConstant.USER_TAGGER_PRICE_SENSITIVITY)
@StrategyInfo(name = "价格敏感度策略", code = RuleConstant.USER_TAGGER_PRICE_SENSITIVITY, desc = "价格敏感度策略")
public class PriceSensitivityRuleStrategy extends UserTaggerStrategy {

    @Override
    boolean checkParam(RuleContext ruleContext, RuleConfig ruleConfig) {
        String configBiz = CommonUtils.getConfigParam(ruleConfig, RuleConstant.USER_TAGGER_PRICE_SENSITIVITY_BIZ);
        String configVal = CommonUtils.getConfigParam(ruleConfig, RuleConstant.USER_TAGGER_PRICE_SENSITIVITY_VAL);
        return StringUtils.isNotBlank(configBiz) && StringUtils.isNotBlank(configVal);
    }

    @Override
    Pair<Boolean, FailReasonEnum> checkRule(RuleContext ruleContext, RuleConfig ruleConfig, TaggerDataDto taggerDataDto) {
        String configBiz = CommonUtils.getConfigParam(ruleConfig, RuleConstant.USER_TAGGER_PRICE_SENSITIVITY_BIZ);
        String configVal = CommonUtils.getConfigParam(ruleConfig, RuleConstant.USER_TAGGER_PRICE_SENSITIVITY_VAL);
        Integer configValInt = Integer.parseInt(configVal);
        String operator = CommonUtils.getConfigOperator(ruleConfig, RuleConstant.USER_TAGGER_PRICE_SENSITIVITY_VAL);
        OperatorEnum operatorEnum = OperatorEnum.getByCode(operator);
        if (Objects.isNull(operatorEnum)) {
            QMonitor.recordOne("price_sensitivity_strategy_operator_error");
            return Pair.of(false, FailReasonEnum.OPERATOR_NOT_MATCH);
        }
        TaggerDataDto.PriceSensitivity priceSensitivity = taggerDataDto.getPriceSensitivity();
        if (Objects.isNull(priceSensitivity)) {
            return Pair.of(false, FailReasonEnum.RESULT_FIELDS_MISSING);
        }
        Integer bizPrice = getBizPrice(priceSensitivity, configBiz);
        if (Objects.isNull(bizPrice)) {
            return Pair.of(false, FailReasonEnum.RESULT_FIELDS_MISSING);
        }
        // 使用操作符比较两个值，第一个值是用户参数，第二个值是配置参数
        if (operatorEnum.compareVal(bizPrice, configValInt)) {
            return Pair.of(true, null);
        }
        return Pair.of(false, FailReasonEnum.RICE_SENSITIVITY_MISSED);
    }

    private Integer getBizPrice(TaggerDataDto.PriceSensitivity priceSensitivity, String biz) {
        if (FLIGHT.equals(biz)) {
            return priceSensitivity.getFlight();
        }
        if (HOTEL.equals(biz)) {
            return priceSensitivity.getHotel();
        }
        if (TRAIN.equals(biz)) {
            return priceSensitivity.getTrain();
        }
        if (TICKET.equals(biz)) {
            return priceSensitivity.getTicket();
        }
        if (TRAVEL.equals(biz)) {
            return priceSensitivity.getTravel();
        }
        return null;
    }
}
