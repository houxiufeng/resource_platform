package com.qunar.marketing.resource.platform.engine.service.rule.userTagger;

import com.google.common.collect.ImmutableMap;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.SmartUvDqInvoker;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.RuleConfig;
import com.qunar.marketing.resource.platform.engine.model.RuleContext;
import com.qunar.marketing.resource.platform.engine.model.RuleResult;
import com.qunar.marketing.resource.platform.engine.service.rule.AbstractRuleStrategy;
import com.qunar.marketing.resource.platform.position.model.dto.TaggerDataDto;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.tuple.Pair;

import javax.annotation.Resource;
import java.util.Objects;

/**
 * @author junshen.wang
 */
@Slf4j
public abstract class UserTaggerStrategy extends AbstractRuleStrategy {

    static final String FLIGHT = "flight";
    static final String I_FLIGHT = "iFlight";
    static final String HOTEL = "hotel";
    static final String I_HOTEL = "iHotel";
    static final String TRAIN = "train";
    static final String TICKET = "ticket";
    static final String TRAVEL = "travel";

    @Resource
    private SmartUvDqInvoker smartUvDqInvoker;

    @Override
    public RuleResult doExecute(RuleContext ruleContext, RuleConfig ruleConfig) {
        String userName = ruleContext.getReqContext().getUserName();
        // 参数校验
        if (!checkParam(ruleContext, ruleConfig)) {
            log.info("UserTaggerStrategy param missing, strategy={}, ruleContext={}, ruleConfig={}", this.getClass().getSimpleName(), JsonUtils.toJson(ruleContext), JsonUtils.toJson(ruleConfig));
            return failResult(FailReasonEnum.PARAM_MISSING);
        }
        // 查询用户uv数据
        TaggerDataDto taggerDataDto = smartUvDqInvoker.queryTaggerData(userName);
        if (Objects.isNull(taggerDataDto)) {
            log.info("UserTaggerStrategy_not_pass_taggerDataDto_is_null, strategy={}, userName={}", this.getClass().getSimpleName(), userName);
            return failResult(FailReasonEnum.CHECK_NO_PASS);
        }

        // 校验判断
        Pair<Boolean, FailReasonEnum> checkResult = checkRule(ruleContext, ruleConfig, taggerDataDto);
        if (!checkResult.getLeft()) {
            QMonitor.recordOne("UserTaggerStrategy_not_pass", ImmutableMap.of("strategyName", this.getClass().getSimpleName()));
            log.info("UserTaggerStrategy_not_pass, strategy={}, userName={} taggerDataDto={}", this.getClass().getSimpleName(), userName, JsonUtils.toJson(taggerDataDto));
            return failResult(checkResult.getRight());
        }
        return successResult();
    }

    abstract boolean checkParam(RuleContext ruleContext, RuleConfig ruleConfig);

    abstract Pair<Boolean, FailReasonEnum> checkRule(RuleContext ruleContext, RuleConfig ruleConfig, TaggerDataDto taggerDataDto);
}
