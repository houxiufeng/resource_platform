package com.qunar.marketing.resource.platform.engine.model;

import com.qunar.marketing.resource.platform.position.demo.ConditionModel;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import lombok.Data;

import java.util.List;

/**
 * @Author zichengc.li
 * @Date 2024/12/20 19:47
 * @Description 行为请求上下文
 */
@Data
public class ActionContext {

    private UserRequestContext reqContext;

    private ResourceContext resourceContext;

    private List<ConditionModel> actionContent;

    private PromoteActivityStrategyHistoryDomain strategyConfig;

}
