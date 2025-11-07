package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs;

import com.gobrs.async.core.anno.Task;
import com.google.common.collect.Lists;
import com.qunar.market.util.JodaTimeUtils;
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
import qunar.tc.qconfig.client.spring.QMapConfig;

import java.text.ParseException;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.COMMA_SPLITTER;
import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.TILDE_SPLITTER;

@Slf4j
@Task(value = "dateRange")
@StrategyInfo(name = "日期段控制策略", code = "dateRange", desc = "日期段控制策略")
public class DateRangeStrategy extends AbstractPositionStrategy {

    public static final String DATE_RANGE = "dateRange";

    @QMapConfig(value = "resource.properties", key = "date_range_white_list", defaultValue = "")
    public static String dateRangeWhiteList;

    @SneakyThrows
    @Override
    protected PositionStrategyResult doExecute(PositionStrategyContext strategyParam) {
        Map<Object, StrategyInstanceConfig> taskConfig = strategyParam.getConfigInfo().getTaskConfig();
        StrategyInstanceConfig strategyInstanceConfig = taskConfig.get(this);
        ConditionConfig conditionConfig = strategyInstanceConfig.getConditionConfig();
        String dateRangeStr = conditionConfig.getValue1();

        boolean judgeResult = judgeDateRange(dateRangeStr);
        LocalDateTime now = LocalDateTime.now();

        if (judgeResult) {
            return createSuccessResult(strategyParam, String.format("current=%s, dateRangeStr=%s", now, dateRangeStr));
        }
        return createFailedResult(strategyParam, String.format("current=%s, dateRangeStr=%s", now, dateRangeStr));
    }

    @Override
    public Collection<? extends CrowdCondition> processCrowdConditionForFrontShow(List<CrowdCondition> values) {
        CrowdCondition crowdCondition = new CrowdCondition();
        crowdCondition.setValue(values.get(0).getConditionConfig().getValue1());
        crowdCondition.setCode(DATE_RANGE);
        crowdCondition.setConfigKey(DATE_RANGE);
        return Lists.newArrayList(crowdCondition);
    }

    @Override
    public String checkMngParam(List<CrowdCondition> crowdConditionList) {
        // 时间范围是否为空
        CrowdCondition tagCodeCondition = crowdConditionList.stream().filter(crowdCondition ->
                crowdCondition.getConfigKey().equals(DATE_RANGE)).findFirst().orElse(null);
        if (tagCodeCondition == null || tagCodeCondition.getValue() == null) {
            return "code:" + DATE_RANGE + " configKey:" + DATE_RANGE + " 值不能为空";
        }
        // 校验时间范围格式
        String dateRangeStr = tagCodeCondition.getValue();
        if (StringUtils.isEmpty(dateRangeStr) || !dateRangeStr.contains("~")) {
            return "code:" + DATE_RANGE + " configKey:" + DATE_RANGE + " 格式异常，请联系前端";
        }
        // 校验时间范围格式
        List<String> dateRangeList = COMMA_SPLITTER.splitToList(dateRangeStr);
        for (String dateRange : dateRangeList) {
            List<String> dateList = TILDE_SPLITTER.splitToList(dateRange.trim());
            if (dateList.size() != 2) {
                return "code:" + DATE_RANGE + " configKey:" + DATE_RANGE + " 格式异常，请联系前端";
            }
        }
        return null;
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

