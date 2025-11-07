package com.qunar.marketing.resource.platform.engine.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @Author zichengc.li
 * @Date 2024/12/16 11:15
 * @Description 规则执行结果
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RuleResult {

    /**
     * 策略名
     */
    private String ruleStrategy;

    /**
     * 策略命中结果（true：命中规则）
     */
    private boolean ruleResult;

    /**
     * 策略失败原因
     */
    private String ruleFailReason;

}
