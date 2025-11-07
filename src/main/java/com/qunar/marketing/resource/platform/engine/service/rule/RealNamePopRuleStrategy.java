package com.qunar.marketing.resource.platform.engine.service.rule;

import com.gobrs.async.core.anno.Task;
import com.qunar.marketing.resource.platform.api.invoker.UserInfoDqInvoker;
import com.qunar.marketing.resource.platform.common.model.RealNameVo;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.engine.constants.RuleConstant;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.RuleConfig;
import com.qunar.marketing.resource.platform.engine.model.RuleContext;
import com.qunar.marketing.resource.platform.engine.model.RuleResult;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import lombok.extern.slf4j.Slf4j;

import javax.annotation.Resource;
import java.util.Objects;
import java.util.Optional;

/**
 * @Author zichengc.li
 * @Date 2025/3/20 14:32
 * @Description
 */
@Slf4j
@Task(value = RuleConstant.REAL_NAME_POP_RULE)
@StrategyInfo(name = "实名认证弹窗", code = RuleConstant.REAL_NAME_POP_RULE, desc = "实名认证弹窗")
public class RealNamePopRuleStrategy extends AbstractRuleStrategy {

    @Resource
    private UserInfoDqInvoker userInfoDqInvoker;


    @Override
    public RuleResult doExecute(RuleContext ruleContext, RuleConfig ruleConfig) throws Exception {
        RealNameVo realNameVo = userInfoDqInvoker.queryUserRealNameInfo(ruleContext.getReqContext().getUserId());
        if (Objects.isNull(realNameVo)) {
            return failResult(FailReasonEnum.RESULT_EMPTY);
        }

        boolean pass = Optional.ofNullable(realNameVo).map(RealNameVo::getRealAuthRank).map(rank -> rank < 2).orElse(false);
        if (!pass) {
            log.info("realNamePopStrategy_not_pass, userId={}", ruleContext.getReqContext().getUserId());
            return failResult(FailReasonEnum.RESULT_EMPTY);
        }

        String extractor = CommonUtils.getConfigParam(ruleConfig, RuleConstant.EXTRACTOR);
        return successResultWithExtractor(ruleContext, extractor, realNameVo);
    }


}
