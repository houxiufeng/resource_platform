package com.qunar.marketing.resource.platform.engine.service;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.engine.model.*;
import com.qunar.marketing.resource.platform.engine.service.action.AbstractActionStrategy;
import com.qunar.marketing.resource.platform.position.domain.ResourcePositionDomain;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @Author zichengc.li
 * @Date 2024/12/20 10:59
 * @Description 行为处理引擎
 */
@Slf4j
@Service
public class ActionEngineService {

    @Resource
    private Map<String, AbstractActionStrategy> abstractActionStrategyMap;


    /**
     * 执行行为引擎
     *
     * @param reqContext
     * @param resourceConfig
     * @param ruleResult
     * @return
     */
    public ActionExecuteResult execute(UserRequestContext reqContext, ResourcePositionDomain resourceConfig, RuleExecuteResult ruleResult) {
        long startTime = System.currentTimeMillis();
        try {
            // 获取行为配置内容
            List<ActionContent> actionConfigList = getActionContentList(ruleResult);
            if (CollectionUtils.isEmpty(actionConfigList)) {
                log.info("行为策略配置为空，用户名={}，设备id={}，资源位code={}，活动code={}，策略id={}", reqContext.getUserName(), reqContext.getDiversionIdentification()
                        , resourceConfig.getCode(), ruleResult.getActivityConfig().getCode(), ruleResult.getStrategyConfig().getId());
                QMonitor.recordOne("parse_action_content_error", ImmutableMap.of("resourceCode", resourceConfig.getCode()));
                return buildResult(ruleResult.getResourceContext(), resourceConfig, ruleResult);
            }

            // 构造行为请求上下文
            ActionContext actionContext = new ActionContext();
            actionContext.setReqContext(reqContext);
            actionContext.setStrategyConfig(ruleResult.getStrategyConfig());
            actionContext.setResourceContext(ruleResult.getResourceContext());

            // 行为逻辑处理
            for (ActionContent actionContent : actionConfigList) {
                actionContext.setActionContent(actionContent.getConditionList());
                AbstractActionStrategy actionStrategy = abstractActionStrategyMap.get(actionContent.getCode());

                // 执行 行为策略
                ActionResult actionResult = actionStrategy.execute(actionContext);

                // 执行失败（直接结束，返回空结果）
                if (!actionResult.isActionResult()) {
                    log.info("行为引擎执行失败：用户名={}，设备id={}，资源位code={}，活动code={}，策略id={}，行为配置={}，失败原因={}", reqContext.getUserName(), reqContext.getDiversionIdentification()
                            , resourceConfig.getCode(), ruleResult.getStrategyConfig().getActivityCode(), ruleResult.getStrategyConfig().getId(), printActionConfigLog(actionConfigList), actionResult.getActionFailReason());
                    QMonitor.recordOne("action_engine_execute_fail", ImmutableMap.of("resourceCode", resourceConfig.getCode()));
                    return null;
                }

                log.info("行为引擎执行完成：用户名={}，设备id={}，资源位code={}，活动code={}，策略id={}，行为配置={}，执行结果={}", reqContext.getUserName(), reqContext.getDiversionIdentification()
                        , resourceConfig.getCode(), ruleResult.getStrategyConfig().getActivityCode(), ruleResult.getStrategyConfig().getId(), printActionConfigLog(actionConfigList), actionResult.getActionFailReason());
            }

            // 执行成功
            log.info("行为引擎执行成功：用户名={}，设备id={}，资源位code={}，活动code={}，策略id={}，行为配置={}", reqContext.getUserName(), reqContext.getDiversionIdentification()
                    , resourceConfig.getCode(), ruleResult.getStrategyConfig().getActivityCode(), ruleResult.getStrategyConfig().getId(), printActionConfigLog(actionConfigList));
            QMonitor.recordOne("action_engine_execute_success", ImmutableMap.of("resourceCode", resourceConfig.getCode()));
            return buildResult(actionContext.getResourceContext(), resourceConfig, ruleResult);
        } finally {
            QMonitor.recordQuantile("action_engine_execute_process_" + resourceConfig.getCode(), System.currentTimeMillis() - startTime);
        }
    }


    /**
     * 构造返回结果
     *
     * @param resourceContext
     * @param resourceConfig
     * @param ruleResult
     * @return
     */
    private ActionExecuteResult buildResult(ResourceContext resourceContext, ResourcePositionDomain resourceConfig, RuleExecuteResult ruleResult) {
        return ActionExecuteResult.builder()
                .resourceConfig(resourceConfig)
                .activityConfig(ruleResult.getActivityConfig())
                .strategyConfig(ruleResult.getStrategyConfig())
                .resourceContext(resourceContext).build();
    }


    /**
     * 打印行为配置
     *
     * @param actionConfigList 行为配置
     * @return
     */
    private String printActionConfigLog(List<ActionContent> actionConfigList) {
        return JsonUtils.toJson(
                actionConfigList.stream().filter(a -> CollectionUtils.isNotEmpty(a.getConditionList())).map(a -> {
                    String condition = JsonUtils.toJson(a.getConditionList().stream().map(c -> "{" + c.getConfigKey() + "=" + c.getValue() + "}").collect(Collectors.toList()));
                    return "行为code：" + a.getCode() + "，行为条件：" + condition;
                }).collect(Collectors.toList())
        );
    }


    /**
     * 获取行为配置内容
     *
     * @param ruleResult 规则执行结果
     * @return
     */
    private List<ActionContent> getActionContentList(RuleExecuteResult ruleResult) {
        // 判断是否跳过行为策略，true：跳过行为
        if (ruleResult.getResourceContext().isSkipAction()) {
            return null;
        }
        List<ActionContent> actionConfigList = JsonUtils.fromJson(ruleResult.getStrategyConfig().getActionConfig(), JsonUtils.buildCollectionType(List.class, ActionContent.class));

        // 判断此策略是否需要行为的提取器
        if (ruleResult.getResourceContext().getActionExtractorMap().containsKey(ruleResult.getStrategyConfig().getId())) {
            if (CollectionUtils.isEmpty(actionConfigList)) {
                actionConfigList = Lists.newArrayList();
            }
            actionConfigList.add(ActionContent.builder().code("extractorAction").build());
        }

        return actionConfigList;
    }


}
