package com.qunar.marketing.resource.platform.common.model;

import java.util.List;

import lombok.Data;

/**
 * @author leileil.zhang
 */
@Data
public class ActivityPerceptionVO {

    /**
     * 券过期截止时间
     */
    private Long endDate;

    /**
     * 券列表
     */
    private List<AvailableCoupon> success;
}
