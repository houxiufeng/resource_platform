package com.qunar.marketing.resource.platform.engine.model;

import com.qunar.marketing.resource.platform.position.domain.PromoteActivityHistoryDomain;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.domain.ResourcePositionDomain;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @Author zichengc.li
 * @Date 2024/12/23 15:14
 * @Description 行为执行结果
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActionExecuteResult {

    /**
     * 资源位上下文
     */
    private ResourceContext resourceContext;

    /**
     * 资源位配置
     */
    private ResourcePositionDomain resourceConfig;

    /**
     * 活动配置
     */
    private PromoteActivityHistoryDomain activityConfig;

    /**
     * 策略配置
     */
    private PromoteActivityStrategyHistoryDomain strategyConfig;

}
