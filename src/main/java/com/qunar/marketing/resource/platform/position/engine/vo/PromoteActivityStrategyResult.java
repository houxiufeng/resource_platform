package com.qunar.marketing.resource.platform.position.engine.vo;

import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 活动策略结果
 * */
@Data
@NoArgsConstructor
public class PromoteActivityStrategyResult {
    //活动id
    private String activityId;
    //活动优先级
    private String activityPriority;
    //活动版本
    private Long version;
    //策略组id
    private Long strategyId;
    //策略组优先级
    private String strategyPriority;
    //策略组信息
    private PromoteActivityStrategyHistoryDomain strategyHistoryDomain;

}
