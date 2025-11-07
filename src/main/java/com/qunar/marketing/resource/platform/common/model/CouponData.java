package com.qunar.marketing.resource.platform.common.model;

import lombok.Data;

import java.util.List;

/**
 * @author yunhe.wei
 */
@Data
public class CouponData {
    private List<AvailableCoupon> success;
    private List failed;
    private Long endDate;
    private boolean newUser;
    private boolean acquire;
    private boolean canGrant;
    //券底图，通过资源位来配置
    private String frameImg;

}
