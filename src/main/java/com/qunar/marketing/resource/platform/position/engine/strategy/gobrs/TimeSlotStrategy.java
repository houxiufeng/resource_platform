package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs;

import com.gobrs.async.core.anno.Task;
import com.google.common.base.Splitter;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.marketing.resource.platform.position.demo.ConditionConfig;
import com.qunar.marketing.resource.platform.position.demo.CrowdCondition;
import com.qunar.marketing.resource.platform.position.demo.StrategyInstanceConfig;
import com.qunar.marketing.resource.platform.position.engine.AbstractPositionStrategy;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyResult;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.joda.time.DateTime;
import qunar.tc.qconfig.client.spring.QMapConfig;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * @Author zichengc.li
 * @Date 2024/1/16 16:58
 * @Description
 */
@Slf4j
@Task(value = "timeSlot")
@StrategyInfo(name = "时间段控制", code = "timeSlot", desc = "时间段控制")
public class TimeSlotStrategy extends AbstractPositionStrategy {

    public static final String TIME_SLOT = "timeSlot";

    @QMapConfig(value = "resource.properties", key = "time_slot_white_list", defaultValue = "")
    public static String timeSlotWhiteList;



    @SneakyThrows
    @Override
    protected PositionStrategyResult doExecute(PositionStrategyContext strategyParam) {
        Map<Object, StrategyInstanceConfig> taskConfig = strategyParam.getConfigInfo().getTaskConfig();
        StrategyInstanceConfig strategyInstanceConfig = taskConfig.get(this);
        ConditionConfig conditionConfig = strategyInstanceConfig.getConditionConfig();
        String timeSlotStr = conditionConfig.getValue1();

        // 判断当前时间是否在固定时间段内，timeSlotStr示例："0-1,1-8,8-15,15-23"
        boolean judgeResult = judgeTimeSlot(timeSlotStr);
        log.info("[TimeSlotStrategy]策略执行结果={}, curHour={}, timeSlotStr={}, resourcePosCode={}", judgeResult, DateTime.now().getHourOfDay(), timeSlotStr, strategyParam.getUserRequestContext().getResourcePosCode());
        QMonitor.recordOne("time_slot_strategy_judge_time_slot_result", ImmutableMap.of("result", String.valueOf(judgeResult)));

        // 白名单校验
        if (judgeTimeSlot(timeSlotWhiteList)) {
            return createSuccessResult(strategyParam, String.format("curHour=%s, timeSlotWhiteList=%s", DateTime.now().getHourOfDay(), timeSlotWhiteList));
        }

        if (judgeResult) {
            return createSuccessResult(strategyParam, String.format("curHour=%s, timeSlotStr=%s", DateTime.now().getHourOfDay(), timeSlotStr));
        }
        return createFailedResult(strategyParam, String.format("curHour=%s, timeSlotStr=%s", DateTime.now().getHourOfDay(), timeSlotStr));
    }


    @Override
    public Collection<? extends CrowdCondition> processCrowdConditionForFrontShow(List<CrowdCondition> values) {
        CrowdCondition crowdCondition1 = new CrowdCondition();
        crowdCondition1.setValue(values.get(0).getConditionConfig().getValue1());
        crowdCondition1.setCode(TIME_SLOT);
        crowdCondition1.setConfigKey(TIME_SLOT);
        return Lists.newArrayList(crowdCondition1);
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

