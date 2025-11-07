package com.qunar.marketing.resource.platform.position.schedule;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JodaTimeUtils;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.support.MybatisManager;
import com.qunar.marketing.resource.platform.position.demo.CrowdCondition;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityHistoryDomain;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.enums.ActivityEventEnum;
import com.qunar.marketing.resource.platform.position.enums.ActivityStatusEnum;
import com.qunar.marketing.resource.platform.position.event.NocEvent;
import com.qunar.marketing.resource.platform.utils.ApplicationUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QMapConfig;
import qunar.tc.qschedule.config.QSchedule;
import qunar.tc.schedule.Parameter;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import java.text.ParseException;
import java.util.*;
import java.util.stream.Collectors;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.COMMA_SPLITTER;
import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.TILDE_SPLITTER;

/**
 * 活动到期通知
 * @author xiaokai.lin
 * @date 2024/9/20 15:47
 */
@Slf4j
@Component
public class ActivityExpireNoticeChecker {

    @Resource
    private MybatisManager mybatisManager;

    @QMapConfig(value = "resource.properties", key = "activity_expire_notice_days", defaultValue = "5")
    private static int activityExpireNoticeDays;

    @QSchedule("mkt.resource.platform.activity.expire.notice.check")
    public void run(Parameter parameter) throws Exception {
        Example example = new Example(PromoteActivityHistoryDomain.class);
        example.createCriteria().andEqualTo("status", ActivityStatusEnum.ONLINE.getCode());
        List<PromoteActivityHistoryDomain> activities = mybatisManager.selectActivityHistoryByExample(example);
        // 是否到有效期
        Date now = new Date();
        activities.forEach(activity -> {
            Date endTime = activity.getEndTime();
            if (endTime.after(now) && JodaTimeUtils.diffDay(now, endTime) <= activityExpireNoticeDays) {
                NocEvent nocEvent = new NocEvent(activity, ActivityEventEnum.ACTIVITY_EXPIRE.getCode());
                ApplicationUtil.configurableApplicationContext.publishEvent(nocEvent);
            }
        });
        // 含时间段策略
        List<PromoteActivityStrategyHistoryDomain> strategies = activities.stream()
                .map(this::getActivityStrategy).flatMap(List::stream)
                .filter(strategy -> StringUtils.isNotEmpty(strategy.getCrowdConfig()) && strategy.getCrowdConfig().contains("dateRange"))
                .collect(Collectors.toList());
        // 是否到有效期
        strategies.forEach(strategy -> {
            Date lastEndDate = getRangeMaxEndDate(strategy);
            if (lastEndDate != null && lastEndDate.after(now) && JodaTimeUtils.diffDay(now, lastEndDate) <= activityExpireNoticeDays) {
                // 获取活动信息
                PromoteActivityHistoryDomain activity = activities.stream().filter(item ->
                        item.getVersion().equals(strategy.getActivityVersion()) &&
                                item.getCode().equals(strategy.getActivityCode()))
                        .findFirst().orElse(null);
                NocEvent nocEvent = new NocEvent(activity, ActivityEventEnum.STRATEGY_EXPIRE.getCode(), strategy);
                ApplicationUtil.configurableApplicationContext.publishEvent(nocEvent);
            }
        });
    }

    /**
     * 获取时间范围的最大结束时间
     * @param strategy 策略信息
     * @return         日期
     */
    public Date getRangeMaxEndDate(PromoteActivityStrategyHistoryDomain strategy) {
        Long id = strategy.getId();
        try {
            // 解析策略配置
            CrowdCondition crowdCondition = JsonUtils.fromJson(strategy.getCrowdConfig(), CrowdCondition.class);
            if (Objects.isNull(crowdCondition)) {
                log.info("get_range_max_end_date_date_crowd_empty, id={}", id);
                return null;
            }
            List<CrowdCondition> conditions = crowdCondition.getCrowdConditions().stream().flatMap(x ->
                    x.getCrowdConditions().stream()).collect(Collectors.toList());
            CrowdCondition condition = conditions.stream().filter(item ->
                    "dateRange".equals(item.getConfigKey()))
                    .findFirst().orElse(null);
            if (condition == null) {
                log.error("get_range_max_end_date_date_range_error, id:{}", id);
                QMonitor.recordOne("get_range_max_end_date_date_range_error");
                return null;
            }
            // 获取结束时间
            String dateRangeStr = condition.getConditionConfig().getValue1();
            List<String> dateRangeList = COMMA_SPLITTER.splitToList(dateRangeStr);
            return dateRangeList.stream().map(dateRange -> {
                List<String> dateList = TILDE_SPLITTER.splitToList(dateRange.trim());
                try {
                    return JodaTimeUtils.parse(dateList.get(1), JodaTimeUtils.FORMAT_YYYY_MM_DD_HH_MM_SS);
                } catch (ParseException e) {
                    throw new RuntimeException(e);
                }
            }).max(Comparator.comparing(Date::getTime)).orElse(null);
        } catch (Exception e) {
            log.error("get_range_max_end_date_error, id:{}", id, e);
            QMonitor.recordOne("get_range_max_end_date_error");
        }
        return null;
    }

    /**
     * 获取策略信息
     * @param activity 活动信息
     * @return         策略列表
     */
    private List<PromoteActivityStrategyHistoryDomain> getActivityStrategy(PromoteActivityHistoryDomain activity) {
        String code = activity.getCode();
        Integer version = activity.getVersion();
        try {
            Example example = new Example(PromoteActivityStrategyHistoryDomain.class);
            Example.Criteria criteria = example.createCriteria();
            criteria.andEqualTo("activityCode", code);
            criteria.andEqualTo("activityVersion", version);
            return mybatisManager.selectStrategyHistoryByExample(example);
        } catch (Exception e) {
            log.error("get_activity_strategy_error, code:{}, version:{}", code, version, e);
            QMonitor.recordOne("get_activity_strategy_error");
        }
        return Collections.emptyList();
    }
}
