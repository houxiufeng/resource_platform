package com.qunar.marketing.resource.platform.common.model;

import lombok.Data;

import java.util.List;

/**
 * 小程序业务线券信息
 * @author xiaokai.lin
 * @date 2024/4/2 15:11
 */
@Data
public class AppletBizCouponInfo {

    private String biz;
    private Double maxDiscountAmount;
    private String maxDiscountBiz;
    private List<Tab> tab;
    private List<CouponList> couponList;

    @Data
    public static class Tab {
        private String title;
        private Integer count;
        private Double maxDiscountAmount;
    }

    @Data
    public static class CouponList {
        private String couponId;
        private String couponType;
        private String couponName;
        private String biz;
        private String icon;
        private String useUrl;
        private AvailableCoupon.CouponValue couponValue;
        private String startDate;
        private String endDate;
        private Integer status;
        private String bdColor;
        private String buttonColor;
        private String desc;
    }
}
