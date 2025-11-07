package com.qunar.marketing.resource.platform.position.enums;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JodaTimeUtils;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.position.model.TimePeriodContent;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.joda.time.DateTime;

import java.util.Date;
import java.util.List;

/**
 * 素材时间段控制时间类型
 * @author xiaokai.lin
 * @date 2025/1/2 18:58
 */
@Slf4j
@Getter
@AllArgsConstructor
public enum TimeTypeEnum {

    ALL_DAY(1, "全天") {
        @Override
        public boolean hit(TimePeriodContent content) {
            return true;
        }

        @Override
        public boolean check(TimePeriodContent content) {
            return true;
        }
    },

    SINGLE_TIME(2, "单时间段") {
        @Override
        public boolean hit(TimePeriodContent content) {
            return hitTime(content.getTimeslots().get(0), new Date());
        }

        @Override
        public boolean check(TimePeriodContent content) {
            List<TimePeriodContent.Timeslot> timeslots = content.getTimeslots();
            return CollectionUtils.isNotEmpty(timeslots) && checkTime(timeslots.get(0));
        }
    },

    MULTI_TIME(3, "多时间段") {
        @Override
        public boolean hit(TimePeriodContent content) {
            Date now = new Date();
            return content.getTimeslots().stream().anyMatch(item -> hitTime(item, now));
        }

        @Override
        public boolean check(TimePeriodContent content) {
            List<TimePeriodContent.Timeslot> timeslots = content.getTimeslots();
            return CollectionUtils.isNotEmpty(timeslots) && timeslots.stream().allMatch(this::checkTime);
        }
    };

    private final Integer code;

    private final String desc;

    public abstract boolean hit(TimePeriodContent content);

    public abstract boolean check(TimePeriodContent content);

    /**
     * 是否命中时间
     * @param timeslot 时间段
     * @param now      当前时间
     * @return         true:命中时间段
     */
    public boolean hitTime(TimePeriodContent.Timeslot timeslot, Date now) {
        try {
            Date startDate = JodaTimeUtils.getNowAppointTime(now, timeslot.getStartTime());
            Date endDate = JodaTimeUtils.getNowAppointTime(now, timeslot.getEndTime());
            return JodaTimeUtils.isValidDate(now, startDate, endDate);
        } catch (Exception e) {
            log.error("time_type_hit_parse_error, content={}", JsonUtils.toJson(timeslot), e);
            QMonitor.recordOne("time_type_hit_parse_error");
            return false;
        }
    }

    /**
     * 校验时间段
     * @param timeslot 时间段
     * @return         true:时间段合规
     */
    public boolean checkTime(TimePeriodContent.Timeslot timeslot) {
        try {
            Date startTime = JodaTimeUtils.parse(timeslot.getStartTime(), JodaTimeUtils.FORMAT_HH_MM);
            Date endTime = JodaTimeUtils.parse(timeslot.getEndTime(), JodaTimeUtils.FORMAT_HH_MM);
            return startTime.before(endTime);
        } catch (Exception e) {
            log.error("time_type_check_parse_error, content={}", JsonUtils.toJson(timeslot), e);
            QMonitor.recordOne("time_type_check_parse_error");
            return false;
        }
    }
}
