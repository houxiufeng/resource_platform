package com.qunar.marketing.resource.platform.engine.model;

import com.qunar.marketing.resource.platform.position.demo.ConditionModel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @Author zichengc.li
 * @Date 2025/1/16 17:38
 * @Description 规则配置
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RuleConfig {

    /**
     * 策略id
     */
    private Long strategyId;

    /**
     * 规则类code
     */
    private String ruleBeanCode;

    /**
     * 活动编码
     */
    private String activityCode;

    /**
     * 活动版本
     */
    private Integer activityVersion;

    /**
     * 配置内容
     */
    private List<ConditionModel> conditionList;

}
