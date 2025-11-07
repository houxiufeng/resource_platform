package com.qunar.marketing.resource.platform.position.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @Author zichengc.li
 * @Date 2024/9/18 17:31
 * @Description 最大金额的券（通用版）
 * 接口文档：https://wiki.corp.qunar.com/pages/viewpage.action?pageId=978779914
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CouponAmountV2Response {

    private int code;

    private String msg;

    private CouponData data;


    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CouponData {
        private String biz;
        private List<CouponList> couponList;
    }


    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CouponList {
        /**
         * 业务线
         */
        private String biz;

        /**
         * 最大券金额（单位：元，可能存在小数）
         */
        private String realCouponValue;
    }

}
