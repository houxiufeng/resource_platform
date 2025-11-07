package com.qunar.marketing.resource.platform.engine.service.rule;

import com.gobrs.async.core.anno.Task;
import com.google.common.base.Splitter;
import com.google.common.collect.ImmutableMap;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.engine.constants.RuleConstant;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.RuleConfig;
import com.qunar.marketing.resource.platform.engine.model.RuleContext;
import com.qunar.marketing.resource.platform.engine.model.RuleResult;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.joda.time.DateTime;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutionException;

/**
 * @Author zichengc.li
 * @Date 2024/12/20 10:05
 * @Description
 */
@Slf4j
@Task(value = RuleConstant.TIME_SLOT_RULE)
@StrategyInfo(name = "时间段策略", code = RuleConstant.TIME_SLOT_RULE, desc = "时间段过滤")
public class TimeSlotRuleStrategy extends AbstractRuleStrategy {


    @Override
    public RuleResult doExecute(RuleContext ruleContext, RuleConfig ruleConfig) throws ExecutionException {
        String timeSlotStr = CommonUtils.getConfigParam(ruleConfig, RuleConstant.TIME_SLOT);

        // 判断当前时间是否在固定时间段内，timeSlotStr示例："0-1,1-8,8-15,15-23"
        boolean judgeResult = judgeTimeSlot(timeSlotStr);
        log.info("[TimeSlotStrategy]策略执行结果={}, curHour={}, timeSlotStr={}, resourcePosCode={}", judgeResult, DateTime.now().getHourOfDay(), timeSlotStr, ruleContext.getResourceCode());
        QMonitor.recordOne("time_slot_strategy_judge_time_slot_result", ImmutableMap.of("result", String.valueOf(judgeResult)));

        // 校验未通过
        if (!judgeResult) {
            return failResult(FailReasonEnum.CHECK_NO_PASS, "配置值：" + timeSlotStr);
        }

        return successResult();
    }


    /**
     * 判断当前时间是否在固定时间段内
     *
     * @param timeSlotStr timeSlotStr示例："0-1,1-8,8-15,15-23"
     * @return true：在范围内，false：不在范围内
     */
    public boolean judgeTimeSlot(String timeSlotStr) {
        if (StringUtils.isEmpty(timeSlotStr) || !timeSlotStr.contains("-")) {
            return false;
        }
        List<String> timeSlotList = Splitter.on(",").splitToList(timeSlotStr);
        for (String timeSlot : timeSlotList) {
            List<String> hourList = Splitter.on("-").splitToList(timeSlot.trim());
            if (existHourRange(parseHour(hourList.get(0).trim()), parseHour(hourList.get(1).trim()))) {
                return true;
            }
        }
        return false;
    }


    /**
     * 解析小时点
     *
     * @param hourStr 毫秒级时间戳，示例："20"
     * @return 数字小时点，示例：20
     */
    private Integer parseHour(String hourStr) {
        try {
            return Integer.parseInt(hourStr);
        } catch (Exception e) {
            log.error("[TimeSlotStrategy]解析时间点异常, hourStr={}", hourStr, e);
            QMonitor.recordOne("time_slot_strategy_parse_hour_error");
            return null;
        }
    }


    /**
     * 判断当前时间是否在固定小时范围内
     *
     * @param startHour
     * @param endHour
     * @return true：在范围内，false：不在范围内
     */
    public boolean existHourRange(Integer startHour, Integer endHour) {
        if (Objects.isNull(startHour) || Objects.isNull(endHour)) {
            return false;
        }
        int curHour = DateTime.now().getHourOfDay();
        // 起始时间点 == 截止时间点
        if (startHour.equals(endHour)) {
            return startHour.equals(curHour);
        }
        // 起始时间点 < 截止时间点
        if (startHour < endHour) {
            return curHour >= startHour && curHour < endHour;
        }
        // 起始时间点 > 截止时间点
        return curHour < endHour || curHour >= startHour;
    }


}
