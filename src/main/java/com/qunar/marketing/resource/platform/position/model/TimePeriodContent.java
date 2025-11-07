package com.qunar.marketing.resource.platform.position.model;

import com.qunar.marketing.resource.platform.position.enums.DateTypeEnum;
import com.qunar.marketing.resource.platform.position.enums.TimeTypeEnum;
import lombok.Data;

import java.util.List;

/**
 * 时间段控制对象
 * @author xiaokai.lin
 * @date 2025/1/2 18:55
 */
@Data
public class TimePeriodContent {

    /**
     * 时间段控制开关
     */
    private boolean timePeriodSwitch;

    /**
     * 日期类型
     */
    private DateTypeEnum dateType;

    /**
     * 开始日期
     */
    private String startDate;

    /**
     * 结束日期
     */
    private String endDate;

    /**
     * 星期几列表
     */
    private List<String> days;

    /**
     * 时间类型
     */
    private TimeTypeEnum timeType;

    /**
     * 时间段列表
     */
    private List<Timeslot> timeslots;

    @Data
    public static class Timeslot {

        /**
         * 开始时间
         */
        private String startTime;

        /**
         * 结束时间
         */
        private String endTime;
    }
}
