package com.qunar.marketing.resource.platform.engine.model;

import com.google.common.collect.Maps;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;

/**
 * @Author zichengc.li
 * @Date 2024/12/16 11:16
 * @Description 规则请求上下文
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RuleContext {

    /**
     * traceId
     */
    private String traceId;

    /**
     * 策略id
     */
    private long strategyId;

    /**
     * 策略优先级
     */
    private int strategyPriority;

    /**
     * 活动code
     */
    private String activityCode;

    /**
     * 活动版本
     */
    private int activityVersion;

    /**
     * 活动优先级
     */
    private int activityPriority;

    /**
     * 资源位code
     */
    private String resourceCode;

    /**
     * 素材配置
     */
    private String contentConfig;

    /**
     * 处理线程池
     */
    private ExecutorService posExecutor;

    /**
     * 请求参数
     */
    private UserRequestContext reqContext;

    /**
     * 策略配置
     */
    private PromoteActivityStrategyHistoryDomain strategyConfig;

    /**
     * 规则执行结果
     */
    private volatile Map<String, List<RuleResult>> ruleResultMap = Maps.newConcurrentMap();

    /**
     * 资源位上下文
     */
    private ResourceContext resourceContext = new ResourceContext();

}
