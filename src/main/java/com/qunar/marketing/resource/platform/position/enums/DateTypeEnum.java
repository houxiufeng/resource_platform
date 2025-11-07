package com.qunar.marketing.resource.platform.position.enums;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JodaTimeUtils;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.position.model.TimePeriodContent;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.joda.time.DateTime;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;

/**
 * 素材时间段控制日期类型
 * @author xiaokai.lin
 * @date 2025/1/2 18:56
 */
@Slf4j
@Getter
@AllArgsConstructor
public enum DateTypeEnum {

    APPOINT_DATE(1, "指定日期") {
        @Override
        public boolean hit(TimePeriodContent content) {
            try {
                Date now = new Date();
                Date startDate = JodaTimeUtils.parse(content.getStartDate(), JodaTimeUtils.FORMAT_YYYY_MM_DD);
                Date endDateTemp = JodaTimeUtils.parse(content.getEndDate(), JodaTimeUtils.FORMAT_YYYY_MM_DD);
                Date endDate = new DateTime(endDateTemp).plusDays(1).minusMillis(1).toDate();
                return JodaTimeUtils.isValidDate(now, startDate, endDate);
            } catch (Exception e) {
                log.error("date_type_hit_parse_error, content={}", JsonUtils.toJson(content), e);
                QMonitor.recordOne("date_type_hit_parse_error");
            }
            return false;
        }

        @Override
        public boolean check(TimePeriodContent content) {
            try {
                Date startDate = JodaTimeUtils.parse(content.getStartDate(), JodaTimeUtils.FORMAT_YYYY_MM_DD);
                Date endDate = JodaTimeUtils.parse(content.getEndDate(), JodaTimeUtils.FORMAT_YYYY_MM_DD);
                return startDate.before(endDate);
            } catch (Exception e) {
                log.error("date_type_check_parse_error, content={}", JsonUtils.toJson(content), e);
                QMonitor.recordOne("date_type_check_parse_error");
            }
            return false;
        }
    },

    EVERY_WEEK(2, "每周") {
        @Override
        public boolean hit(TimePeriodContent content) {
            return content.getDays().contains(LocalDate.now().getDayOfWeek().name());
        }

        @Override
        public boolean check(TimePeriodContent content) {
            List<String> days = content.getDays();
            if (CollectionUtils.isEmpty(days)) {
                return false;
            }
            for (String day : days) {
                try {
                    DayOfWeek.valueOf(day);
                } catch (Exception e) {
                    log.error("date_type_week_error, content={}", content, e);
                    QMonitor.recordOne("date_type_week_error");
                    return false;
                }
            }
            return true;
        }
    };

    private final Integer code;

    private final String desc;

    public abstract boolean hit(TimePeriodContent content);

    public abstract boolean check(TimePeriodContent content);
}
