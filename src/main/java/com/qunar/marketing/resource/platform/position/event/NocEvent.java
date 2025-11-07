package com.qunar.marketing.resource.platform.position.event;

import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import org.springframework.context.ApplicationEvent;

public class NocEvent extends ApplicationEvent {

    private String action;
    private String operator;
    private PromoteActivityStrategyHistoryDomain strategy;

    public NocEvent(Object source, String action) {
        super(source);
        this.action = action;
    }

    public NocEvent(Object source, String action, String operator) {
        super(source);
        this.action = action;
        this.operator = operator;
    }

    public NocEvent(Object source, String action, PromoteActivityStrategyHistoryDomain strategy) {
        super(source);
        this.action = action;
        this.strategy = strategy;
    }

    public String getAction() {
        return action;
    }

    public String getOperator() {
        return operator;
    }

    public PromoteActivityStrategyHistoryDomain getStrategy() {
        return strategy;
    }
}
