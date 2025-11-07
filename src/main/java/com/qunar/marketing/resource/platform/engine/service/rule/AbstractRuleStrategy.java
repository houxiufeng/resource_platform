package com.qunar.marketing.resource.platform.engine.service.rule;

import com.gobrs.async.core.TaskSupport;
import com.gobrs.async.core.task.AsyncTask;
import com.google.common.collect.ImmutableMap;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.ActionExtractor;
import com.qunar.marketing.resource.platform.engine.model.RuleConfig;
import com.qunar.marketing.resource.platform.engine.model.RuleContext;
import com.qunar.marketing.resource.platform.engine.model.RuleResult;
import com.qunar.marketing.resource.platform.engine.service.RuleEngineService;
import com.qunar.marketing.resource.platform.position.engine.StrategyInfo;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import lombok.extern.slf4j.Slf4j;

import java.util.Objects;

import static com.qunar.marketing.resource.platform.position.service.WhiteUserService.whiteUserJumpStrategy;

/**
 * @Author zichengc.li
 * @Date 2024/12/12 16:40
 * @Description 规则处理抽象类
 */
@Slf4j
public abstract class AbstractRuleStrategy extends AsyncTask<RuleContext, RuleResult> implements RuleStrategy {


    @Override
    public RuleResult task(RuleContext ruleContext, TaskSupport taskSupport) {
        long startTime = System.currentTimeMillis();
        try {
            // 获取规则条件
            RuleConfig ruleConfig = RuleEngineService.getRuleConfig(ruleContext.getStrategyId(), this);
            if (Objects.isNull(ruleConfig)) {
                log.info("do_execute_rule_strategy_config_empty, ruleContext={}", JsonUtils.toJson(ruleContext));
                QMonitor.recordOne("do_execute_rule_strategy_config_empty", ImmutableMap.of("ruleCode", getRuleName()));
                return executeResult(ruleContext, taskSupport, failResult(FailReasonEnum.CONFIG_GET_NULL));
            }

            // 校验规则白名单
            if (checkWhite(ruleContext)) {
                return executeResult(ruleContext, taskSupport, successResult());
            }

            // 执行规则
            RuleResult ruleResult = doExecute(ruleContext, ruleConfig);

            // 返回规则结果
            QMonitor.recordOne("do_execute_rule_strategy_result_" + ruleResult.isRuleResult(), ImmutableMap.of("ruleCode", getRuleName()));
            return executeResult(ruleContext, taskSupport, ruleResult);
        } catch (Throwable ex) {
            log.error("do_execute_rule_strategy_error, ruleContext={}", JsonUtils.toJson(ruleContext), ex);
            QMonitor.recordOne("do_execute_rule_strategy_error", ImmutableMap.of("ruleCode", getRuleName()));
            return executeResult(ruleContext, taskSupport, failResult(FailReasonEnum.EXECUTE_ERROR));
        } finally {
            QMonitor.recordQuantile("do_execute_rule_strategy_total", System.currentTimeMillis() - startTime, ImmutableMap.of("ruleCode", getRuleName()));
        }
    }


    @Override
    public boolean necessary(RuleContext ruleContext, TaskSupport support) {
        support.getResultMap().remove(this.getClass());
        return ruleContext.getRuleResultMap().get(support.getRuleName()).stream().allMatch(RuleResult::isRuleResult);
    }


    /**
     * 白名单校验
     *
     * @param ruleContext
     * @return
     */
    private boolean checkWhite(RuleContext ruleContext) {
        String ruleCode = getRuleName();
        if (ruleContext.getReqContext().isWhiteUser() && whiteUserJumpStrategy.contains(ruleCode)) {
            UserRequestContext reqContext = ruleContext.getReqContext();
            log.info("do_execute_rule_strategy_white_user, userName={}, uid={}, openId={}, ruleCode={}, strategyId={}, activityCode={}, activityVersion={}",
                    reqContext.getUserName(), reqContext.getUid(), reqContext.getOpenId(), getRuleCode(), ruleContext.getStrategyId(), ruleContext.getActivityCode(), ruleContext.getActivityVersion());
            return true;
        }
        return false;
    }


    /**
     * 构造策略执行结果
     *
     * @return
     */
    private RuleResult executeResult(RuleContext ruleContext, TaskSupport taskSupport, RuleResult ruleResult) {
        ruleContext.getRuleResultMap().get(taskSupport.getRuleName()).add(ruleResult);
        return ruleResult;
    }


    /**
     * 构造策略成功的结果
     *
     * @return
     */
    public RuleResult successResult() {
        return RuleResult.builder().ruleResult(true).ruleStrategy(getRuleCode()).build();
    }


    /**
     * 构造策略成功的结果（行为提取器注入进上下文）
     *
     * @return
     */
    public RuleResult successResultWithExtractor(RuleContext ruleContext, String extractorName, Object result) {
        ActionExtractor actionExtractor = ActionExtractor.builder().extractorName(extractorName).result(result).build();
        ruleContext.getResourceContext().getActionExtractorMap().put(ruleContext.getStrategyId(), actionExtractor);
        return RuleResult.builder().ruleResult(true).ruleStrategy(getRuleCode()).build();
    }


    /**
     * 构造策略失败的结果
     *
     * @param failReasonEnum 失败原因
     * @return
     */
    public RuleResult failResult(FailReasonEnum failReasonEnum) {
        return RuleResult.builder().ruleResult(false).ruleStrategy(getRuleCode()).ruleFailReason(failReasonEnum.getDesc()).build();
    }


    /**
     * 构造策略失败的结果
     *
     * @param failReasonEnum 失败原因
     * @return
     */
    public RuleResult failResult(FailReasonEnum failReasonEnum, String message) {
        return RuleResult.builder().ruleResult(false).ruleStrategy(getRuleCode()).ruleFailReason(failReasonEnum.getDesc() + "，" + message).build();
    }


    /**
     * 获取规则code
     *
     * @return
     */
    public String getRuleCode() {
        return this.getName();
    }


    /**
     * 获取规则名
     *
     * @return
     */
    public String getRuleName() {
        return this.getClass().getAnnotation(StrategyInfo.class).code();
    }


}
