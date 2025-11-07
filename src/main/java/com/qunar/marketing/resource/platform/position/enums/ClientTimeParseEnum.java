package com.qunar.marketing.resource.platform.position.enums;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JodaTimeUtils;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.joda.time.DateTime;

import java.text.ParseException;
import java.util.Date;

/**
 * @Author zichengc.li
 * @Date 2024/4/15 19:48
 * @Description 客户端时间戳解析枚举
 */
@Slf4j
@Getter
@AllArgsConstructor
public enum ClientTimeParseEnum {


    ADR("adr", "60", "安卓") {
        @Override
        public Date parseDate(String timestamp) throws ParseException {
            return new Date(Long.parseLong(timestamp));
        }
    },

    HARMONY("harmony", "50", "鸿蒙") {
        @Override
        public Date parseDate(String timestamp) throws ParseException {
            return new Date(Long.parseLong(timestamp));
        }
    },

    IOS("ios", "80", "ios") {
        @Override
        public Date parseDate(String timestamp) throws ParseException {
            // key=2023-06-08 上午12:34:42.890
            if (timestamp.contains("上午")) {
                if (timestamp.contains("上午12")) {
                    timestamp = timestamp.replace("上午12", "00");
                    Date date = JodaTimeUtils.parse(timestamp, JodaTimeUtils.FORMAT_YYYY_MM_DD_HH_MM_SS);
                    return date;
                }
                timestamp = timestamp.replace("上午", "");
                return JodaTimeUtils.parse(timestamp, JodaTimeUtils.FORMAT_YYYY_MM_DD_HH_MM_SS);
            }
            // key=2023-06-08 下午12:04:12.981
            if (timestamp.contains("下午")) {
                if (timestamp.contains("下午12")) {
                    timestamp = timestamp.replace("下午12", "12");
                    return JodaTimeUtils.parse(timestamp, JodaTimeUtils.FORMAT_YYYY_MM_DD_HH_MM_SS);
                }
                timestamp = timestamp.replace("下午", "");
                Date date = JodaTimeUtils.parse(timestamp, JodaTimeUtils.FORMAT_YYYY_MM_DD_HH_MM_SS);
                return new DateTime(date).plusHours(12).toDate();
            }
            return JodaTimeUtils.parse(timestamp, JodaTimeUtils.FORMAT_YYYY_MM_DD_HH_MM_SS);
        }
    };


    private final String type;

    private final String startWith;

    private final String desc;

    public static final ClientTimeParseEnum[] VALUES = ClientTimeParseEnum.values();


    public abstract Date parseDate(String timestamp) throws ParseException;


    public static Date convertDate(String vid, String timestamp) {
        try {
            if (StringUtils.isEmpty(vid)) {
                QMonitor.recordOne("client_time_parse_vid_empty");
                return null;
            }
            if (StringUtils.isEmpty(timestamp)) {
                QMonitor.recordOne("client_time_parse_timestamp_empty");
                return null;
            }
            for (ClientTimeParseEnum value : VALUES) {
                if (vid.startsWith(value.getStartWith())) {
                    return value.parseDate(timestamp);
                }
            }
            return null;
        } catch (Exception e) {
            log.error("vid_and_timestamp_convert_date_error, vid={}, timestamp={}", vid, timestamp, e);
            QMonitor.recordOne("vid_and_timestamp_convert_date_error");
            return null;
        }
    }


}
