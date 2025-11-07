package com.qunar.marketing.resource.platform.position.demo;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class StrategyInstanceConfig {

    private Long strategyId;

    /**
     * 活动编码
     * */
    private String activityCode;

    /**
     * 活动版本
     * */
    private Integer activityVersion;
    /**
     *  条件配置
     * */
    private ConditionConfig conditionConfig;

    /**
     * 策略的前置节点是什么，大多数情况下就是一个
     */
    private List<String> beanNames;


}
