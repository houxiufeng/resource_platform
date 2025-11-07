package com.qunar.marketing.resource.platform.common.model;

import lombok.Data;

import java.util.List;

/**
 * @Author zichengc.li
 * @Date 2025/3/31 16:20
 * @Description
 */
@Data
public class ThorCouponData {
    private List<ThorCoupon> success;
    private List failed;
    private Long endDate;
    private boolean newUser;
    private boolean acquire;
    private boolean canGrant;
    //券底图，通过资源位来配置
    private String frameImg;
}
