package com.qunar.marketing.resource.platform.common.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;
import java.util.Map;

/**
 * 券信息
 * @author xiaokai.lin
 * @date 2023/11/15 14:20
 */
@Data
public class AvailableCoupon {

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
    private CouponValue couponValue;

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
    private BizProperty bizProperty;

    /**
     * 业务侧使用说明
     */
    private String businessCouponInstruction;

    /**
     * 扩展参数
     */
    private Map<String, String> extendParam;

    /**
     * 券金额信息
     */
    @Data
    public static class CouponValue {

        /**
         * 类型，0：金额类（立减20元），1：折扣类(5折)，2：兑换类(兑换码****)，3：Text
         */
        private int type;

        /**
         * 价格，“¥100”中的100，“7折”中的7，"1张/1个"
         */
        private String number;

        /**
         * 计量单位：个、张
         */
        private String measure;

        /**
         * 要发多少张券
         */
        private int count = 1;

        /**
         * 总量
         */
        private String totalNumber;
    }

    /**
     * 跳转链接信息
     */
    @Data
    public static class BizProperty {

        /**
         * 业务线
         */
        private String biz;

        /**
         * 底图url
         */
        private String imgUrl;

        /**
         * app跳转链接
         */
        private String appUrl;

        /**
         * touch跳转链接
         */
        private String touchUrl;

        /**
         * 微信小程序跳转链接
         */
        private String wxMiniUrl;

        /**
         * 手q小程序跳转URL
         */
        private String qqMiniUrl;

        /**
         * 微信小程序的跳转类型，0：普通跳转，1：小程序首页tabBar的跳转
         */
        private int wxMiniJumpType;

        /**
         * 手q小程序的跳转类型，0：普通跳转，1：小程序首页tabBar的跳转
         */
        private Integer qqMiniJumpType;

        /**
         * 扩展参数
         */
        private String extendParam;
    }
}
