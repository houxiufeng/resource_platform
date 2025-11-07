package com.qunar.marketing.resource.platform.engine.service.rule;

import com.gobrs.async.core.anno.Task;
import com.qunar.market.util.JodaTimeUtils;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.engine.constants.RuleConstant;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.RuleConfig;
import com.qunar.marketing.resource.platform.engine.model.RuleContext;
import com.qunar.marketing.resource.platform.engine.model.RuleResult;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import lombok.extern.slf4j.Slf4j;

import java.text.ParseException;
import java.util.Date;
import java.util.List;
import java.util.concurrent.ExecutionException;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.COMMA_SPLITTER;
import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.TILDE_SPLITTER;


/**
 * @Author zichengc.li
 * @Date 2024/12/20 10:05
 * @Description
 */
@Slf4j
@Task(value = RuleConstant.DATE_RANGE_RULE)
@StrategyInfo(name = "日期范围", code = RuleConstant.DATE_RANGE_RULE, desc = "日期范围过滤")
public class DateRangeRuleStrategy extends AbstractRuleStrategy {


    @Override
    public RuleResult doExecute(RuleContext ruleContext, RuleConfig ruleConfig) throws ExecutionException, ParseException {
        // 校验日期范围
        String dateRangeStr = CommonUtils.getConfigParam(ruleConfig, RuleConstant.DATE_RANGE);
        boolean judgeResult = judgeDateRange(dateRangeStr);

        // 校验未通过
        if (!judgeResult) {
            return failResult(FailReasonEnum.CHECK_NO_PASS);
        }

        return successResult();
    }


    /**
     * 判断当前时间是否在固定时间段内
     *
     * @param dateRangeStr dateRangeStr示例："2024-07-08 10:00:00~2024-07-11 10:00:00,2024-07-15 12:00:00~2024-07-19 20:00:00"
     * @return true：在范围内，false：不在范围内
     */
    public static boolean judgeDateRange(String dateRangeStr) throws ParseException {
        List<String> dateRangeList = COMMA_SPLITTER.splitToList(dateRangeStr);
        Date now = new Date();
        for (String dateRange : dateRangeList) {
            List<String> dateList = TILDE_SPLITTER.splitToList(dateRange.trim());
            Date start = JodaTimeUtils.parse(dateList.get(0), JodaTimeUtils.FORMAT_YYYY_MM_DD_HH_MM_SS);
            Date end = JodaTimeUtils.parse(dateList.get(1), JodaTimeUtils.FORMAT_YYYY_MM_DD_HH_MM_SS);
            //这里之所以取反操作是因为要表述 start <= now <= end, 正常的话before 或者 after 是不包括边界值的
            if (!now.before(start) && !now.after(end)) {
                return true;
            }
        }
        return false;
    }


}
