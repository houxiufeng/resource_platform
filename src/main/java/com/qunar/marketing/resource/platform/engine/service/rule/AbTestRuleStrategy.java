package com.qunar.marketing.resource.platform.engine.service.rule;

import com.gobrs.async.core.anno.Task;
import com.google.common.collect.ImmutableMap;
import com.qunar.datateam.abtest.cache.ABCacheManager;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.AbTestUtil;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.enums.DivisionTypeEnum;
import com.qunar.marketing.resource.platform.common.model.Cparam;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.engine.constants.RuleConstant;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.RuleConfig;
import com.qunar.marketing.resource.platform.engine.model.RuleContext;
import com.qunar.marketing.resource.platform.engine.model.RuleResult;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;

import java.util.Optional;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.APP_CODE;

/**
 * @Author zichengc.li
 * @Date 2024/12/16 18:45
 * @Description
 */
@Slf4j
@Task(value = RuleConstant.AB_TEST_RULE)
@StrategyInfo(name = "AB实验策略", code = RuleConstant.AB_TEST_RULE, desc = "AB实验过滤")
public class AbTestRuleStrategy extends AbstractRuleStrategy {


    @Override
    public RuleResult doExecute(RuleContext ruleContext, RuleConfig ruleConfig) {
        String expNum = CommonUtils.getConfigParam(ruleConfig, RuleConstant.EXP_NUM);
        String buckets = CommonUtils.getConfigParam(ruleConfig, RuleConstant.BUCKETS);
        if (StringUtils.isBlank(expNum) || StringUtils.isBlank(buckets)) {
            QMonitor.recordOne("AbTestRuleStrategy_param_check_blank");
            log.info("AbTestRuleStrategy_param_check_blank, expNum={}, buckets={}, userName={}", expNum, buckets, StringUtils.defaultIfEmpty(ruleContext.getReqContext().getUserName(), ruleContext.getReqContext().getOpenId()));
            return failResult(FailReasonEnum.PARAM_MISSING);
        }

        // 获取分流依据
        String divideType = ABCacheManager.getInstance().getDivisionType(expNum);

        // 获取分流标识符
        String divideValue;
        if (DivisionTypeEnum.USER_NAME.getCode().equals(divideType)) {
            divideValue = ruleContext.getReqContext().getUserName();
        } else if (DivisionTypeEnum.OPENID.getCode().equals(divideType)) {
            divideValue = ruleContext.getReqContext().getOpenId();
        }  else if (DivisionTypeEnum.APP_GID.getCode().equals(divideType)) {
            divideValue = Optional.ofNullable(ruleContext.getReqContext().getCParam())
                    .map(s -> JsonUtils.fromJson(s, Cparam.class))
                    .map(c -> c.getGid())
                    .orElse(null);
        } else {
            divideValue = ruleContext.getReqContext().getUid();
        }

        // 进行实验分流
        String bucket = AbTestUtil.getSlotId(expNum, divideValue, APP_CODE).orElse(StringUtils.EMPTY);

        ruleContext.getResourceContext().setAbTestHits(ImmutableMap.of(expNum, bucket));

        // 未命中实验
        if (StringUtils.isBlank(bucket) || !buckets.contains(bucket)) {
            return failResult(FailReasonEnum.EXPIRE_MISSED, "配置桶：" + buckets + "，命中桶：" + bucket);
        }

        return successResult();
    }


}
