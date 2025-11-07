package com.qunar.marketing.resource.platform.engine.service.rule;

import com.gobrs.async.core.anno.Task;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.marketing.resource.platform.common.support.RedisManager;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.engine.constants.RuleConstant;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.RuleConfig;
import com.qunar.marketing.resource.platform.engine.model.RuleContext;
import com.qunar.marketing.resource.platform.engine.model.RuleResult;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.enums.FreqTypeEnum;
import com.qunar.marketing.resource.platform.position.service.FrequencyService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import javax.annotation.Resource;
import java.util.concurrent.ExecutionException;

import static com.qunar.marketing.resource.platform.common.constants.RedisConstant.MATERIAL_FREQ_LIMIT_KEY;

/**
 * @Author zichengc.li
 * @Date 2024/12/20 10:06
 * @Description
 */
@Slf4j
@Task(value = RuleConstant.FREQUENCY_RULE)
@StrategyInfo(name = "频控策略", code = RuleConstant.FREQUENCY_RULE, desc = "频控过滤")
public class FrequencyRuleStrategy extends AbstractRuleStrategy {

    @Resource
    private RedisManager redisManager;

    @Resource
    private FrequencyService frequencyService;


    @Override
    public RuleResult doExecute(RuleContext ruleContext, RuleConfig ruleConfig) throws ExecutionException {

        String dayStr = CommonUtils.getConfigParam(ruleConfig, RuleConstant.DAY);
        String timesStr = CommonUtils.getConfigParam(ruleConfig, RuleConstant.TIMES);
        if (StringUtils.isAnyBlank(dayStr, timesStr)) {
            log.info("FrequencyRuleStrategy param missing, day={}, times={}", dayStr, timesStr);
            return failResult(FailReasonEnum.PARAM_MISSING);
        }
        int day = Integer.parseInt(dayStr);
        int times = Integer.parseInt(timesStr);
        PositionStrategyContext.FreqInfo freqInfo = PositionStrategyContext.FreqInfo.builder()
                .materialFreqDay(day).materialFreqTimes(times).freqType(FreqTypeEnum.ORIGINAL_POP).build();
        ruleContext.getResourceContext().setFreqInfo(freqInfo);
        // 获取用户信息
        String userId = ruleContext.getReqContext().getDiversionIdentification();
        // 是否超过频控
        Long id = ruleContext.getStrategyId();
        String freqKey = String.format(MATERIAL_FREQ_LIMIT_KEY, userId, id);

        // 原弹窗 已超过次数
        if (redisManager.exists(freqKey) && Integer.parseInt(redisManager.get(freqKey)) >= times) {

            // 判断能否出 新弹窗
            boolean isNewPop = frequencyService.canNewPop(userId, id, ruleContext);
            QMonitor.recordOne("frequency_strategy_new_pop_" + isNewPop);
            // 出 新弹窗
            if (isNewPop) {
                freqInfo.setFreqType(FreqTypeEnum.NEW_USER_POP);
                return successResult();
            }

            // 原弹窗、新弹窗 都已经超过次数
            return failResult(FailReasonEnum.FREQUENCY_FILTER);
        }

        // 原弹窗 未超过次数，继续出 原弹窗
        return successResult();
    }


}
