package com.qunar.marketing.resource.platform.position.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * @Author zichengc.li
 * @Date 2024/3/4 11:27
 * @Description 最大金额的券
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CouponAmountResponse {

    private int code;

    private String msg;

    private CouponMaxAmount data;


    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CouponMaxAmount {
        /**
         * 业务线
         */
        private String biz;

        /**
         * 最大券金额（单位：元，可能存在小数）
         */
        private BigDecimal value;
    }

}
