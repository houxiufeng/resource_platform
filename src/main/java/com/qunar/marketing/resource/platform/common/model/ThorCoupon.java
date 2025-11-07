package com.qunar.marketing.resource.platform.common.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.Date;
import java.util.Map;

/**
 * @Author zichengc.li
 * @Date 2025/3/31 16:12
 * @Description
 */
@Data
public class ThorCoupon {

    /**
     * 业务线
     */
    private String biz;

    /**
     * 渠道
     */
    private String channel;

    /**
     * 券ID
     */
    private String couponId;

    /**
     * 业务线对应的券id
     */
    private String couponType;

    /**
     * 券名称
     */
    private String couponName;

    /**
     * 券使用条件
     */
    private String couponCondition;

    /**
     * 券金额
     */
    private AvailableCoupon.CouponValue couponValue;

    /**
     * 开始日期
     */
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date startDate;

    /**
     * 结束日期
     */
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date endDate;

    /**
     * 券状态
     */
    private String status;

    /**
     * 券自定义名称
     */
    private String couponCustomName;

    /**
     * 业务线属性
     */
    private AvailableCoupon.BizProperty bizProperty;

    /**
     * 业务侧使用说明
     */
    private String businessCouponInstruction;

    /**
     * 扩展参数
     */
    private Map<String, String> extendParam;

    // 序列化时使用时间戳格式
    @JsonProperty("startDate")
    public long getStartDateAsTimestamp() {
        return startDate != null ? startDate.getTime() : 0L;
    }

    // 序列化时使用时间戳格式
    @JsonProperty("endDate")
    public long getEndDateAsTimestamp() {
        return endDate != null ? endDate.getTime() : 0L;
    }
}
