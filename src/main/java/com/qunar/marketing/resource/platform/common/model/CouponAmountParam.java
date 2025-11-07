package com.qunar.marketing.resource.platform.common.model;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class CouponAmountParam {
    private String userId;
    private String biz;
    private Integer minAmount;
    private Integer maxAmount;
    private Integer limitCnt;
}
