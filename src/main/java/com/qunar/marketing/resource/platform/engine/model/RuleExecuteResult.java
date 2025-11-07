package com.qunar.marketing.resource.platform.engine.model;

import com.qunar.marketing.resource.platform.position.domain.PromoteActivityHistoryDomain;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @Author zichengc.li
 * @Date 2024/12/20 10:45
 * @Description 规则执行结果
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RuleExecuteResult {

    /**
     * 资源位上下文
     */
    private ResourceContext resourceContext;

    /**
     * 活动配置
     */
    private PromoteActivityHistoryDomain activityConfig;

    /**
     * 策略配置
     */
    private PromoteActivityStrategyHistoryDomain strategyConfig;

}
