package com.qunar.marketing.resource.platform.engine.service.rule;

import com.gobrs.async.core.anno.Task;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.exception.ServiceException;
import com.qunar.marketing.resource.platform.common.invoker.TagInvoker;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.engine.constants.RuleConstant;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.RuleConfig;
import com.qunar.marketing.resource.platform.engine.model.RuleContext;
import com.qunar.marketing.resource.platform.engine.model.RuleResult;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.engine.enums.TagUniqueEnum;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;

import javax.annotation.Resource;

/**
 * @Author zichengc.li
 * @Date 2024/12/17 14:01
 * @Description
 */
@Slf4j
@Task(value = RuleConstant.TAGGER_RULE)
@StrategyInfo(name = "tagger标签策略", code = RuleConstant.TAGGER_RULE, desc = "tagger标签过滤")
public class TaggerRuleStrategy extends AbstractRuleStrategy {

    @Resource
    private TagInvoker tagInvoker;


    @Override
    public RuleResult doExecute(RuleContext ruleContext, RuleConfig ruleConfig) throws ServiceException {
        // 获取策略配置
        String tagCode = CommonUtils.getConfigParam(ruleConfig, RuleConstant.TAG_CODE);
        String tagUnique = CommonUtils.getConfigParam(ruleConfig, RuleConstant.TAG_UNIQUE);
        String tagMatch = CommonUtils.getConfigParam(ruleConfig, RuleConstant.TAG_MATCH);

        // 获取用户信息
        TagUniqueEnum tagUniqueEnum = TagUniqueEnum.getByCode(tagUnique);
        String tagKey = tagUniqueEnum.getTagUnique(ruleContext.getReqContext());
        // 调标签接口匹配
        String tagResult = tagInvoker.queryTag(tagKey, tagCode);
        if (StringUtils.isBlank(tagResult)) {
            log.info("tagger_strategy_result_is_blank, tagKey:{}", tagKey);
            QMonitor.recordOne("tagger_strategy_result_is_blank");
            return failResult(FailReasonEnum.RESULT_EMPTY);
        }

        // 匹配标签返回值
        if (StringUtils.isBlank(tagMatch) || !tagMatch.equals(tagResult)) {
            return failResult(FailReasonEnum.TAGGER_MISSED, "tagCode：" + tagCode + "，配置值：" + tagMatch + "，结果值：" + tagResult);
        }

        return successResult();
    }


}
