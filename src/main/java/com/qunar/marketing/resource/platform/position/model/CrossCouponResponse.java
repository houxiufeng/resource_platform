package com.qunar.marketing.resource.platform.position.model;

import com.qunar.marketing.resource.platform.position.engine.strategy.gobrs.ExternalDependency.CrossNewCouponService;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @Author huihui.yan
 * @Date 2024/5/11
 * @Description
 */
@Data
public class CrossCouponResponse {

    private int code;

    private String msg;

    private CrossCouponDto data;

    @Data
    public static class CrossCouponDto {
        private String showType;
        private String jumpUrl;
        private CrossNewCouponService.ShowData showData;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ShowData {
        private String bannerType;
        private List<CrossNewCouponService.ShowDataCoupon> couponList;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ShowDataCoupon {
        private String imageUrl;
        private String jumpUrl;
        private String crossType;
        private String couponCode;
        private String discountText;
        private String discountType;
        private String discountMainTitle;
        private String discountSubTitle;
        private String discountCorner;
        private String iconUrl;
        private int sort;
    }

}
