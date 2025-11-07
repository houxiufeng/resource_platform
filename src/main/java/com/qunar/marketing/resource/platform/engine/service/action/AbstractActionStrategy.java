package com.qunar.marketing.resource.platform.engine.service.action;

import com.google.common.collect.ImmutableMap;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.engine.model.ActionResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * @Author zichengc.li
 * @Date 2024/12/20 10:58
 * @Description 行为处理抽象类
 */
@Slf4j
public abstract class AbstractActionStrategy implements ActionStrategy {


    /**
     * 执行行为引擎
     *
     * @param actionContext 行为请求上下文
     * @return
     */
    public ActionResult execute(ActionContext actionContext) {
        try {
            // 开始执行
            ActionResult actionResult = doExecute(actionContext);
            if (Objects.isNull(actionResult)) {
                log.info("do_execute_action_strategy_empty, actionContext={}", JsonUtils.toJson(actionContext));
                QMonitor.recordOne("do_execute_action_strategy_empty", ImmutableMap.of("actionCode", getActionCode()));
                return failResult(FailReasonEnum.RESULT_EMPTY);
            }

            // 执行成功
            QMonitor.recordOne("do_execute_action_strategy_success", ImmutableMap.of("actionCode", getActionCode()));
            return actionResult;
        } catch (Exception e) {
            log.error("do_execute_action_strategy_error, actionContext={}", JsonUtils.toJson(actionContext), e);
            QMonitor.recordOne("do_execute_action_strategy_error", ImmutableMap.of("actionCode", getActionCode()));
            return failResult(FailReasonEnum.EXECUTE_ERROR);
        } finally {
            QMonitor.recordOne("do_execute_action_strategy_total", ImmutableMap.of("actionCode", getActionCode()));
        }
    }


    /**
     * 构造行为的结果
     *
     * @return
     */
    public ActionResult buildResult(ActionResult actionResult) {
        actionResult.setActionStrategy(getActionCode());
        return actionResult;
    }


    /**
     * 构造行为成功的结果
     *
     * @return
     */
    public ActionResult successResult() {
        return ActionResult.builder()
                .actionResult(true)
                .actionStrategy(getActionCode()).build();
    }


    /**
     * 构造行为失败的结果
     *
     * @return
     */
    public ActionResult failResult(FailReasonEnum failReasonEnum) {
        return ActionResult.builder()
                .actionResult(false)
                .actionStrategy(getActionCode())
                .actionFailReason(failReasonEnum.getDesc()).build();
    }

    /**
     * 构造行为失败的结果
     *
     * @return
     */
    public ActionResult failResult(FailReasonEnum failReasonEnum, String message) {
        return ActionResult.builder()
                .actionResult(false)
                .actionStrategy(getActionCode())
                .actionFailReason(failReasonEnum.getDesc() + "，" + message).build();
    }


    /**
     * 构造行为跳过的结果
     *
     * @return
     */
    public ActionResult failSkipResult(FailReasonEnum failReasonEnum, String message) {
        return ActionResult.builder()
                .actionResult(true)
                .actionStrategy(getActionCode())
                .actionFailReason(failReasonEnum.getDesc() + "，" + message).build();
    }


    /**
     * 获取行为code
     *
     * @return
     */
    public String getActionCode() {
        return this.getClass().getAnnotation(Service.class).value();
    }


}
