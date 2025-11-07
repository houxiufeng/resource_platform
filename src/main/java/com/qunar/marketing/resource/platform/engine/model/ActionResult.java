package com.qunar.marketing.resource.platform.engine.model;

import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @Author zichengc.li
 * @Date 2024/12/20 19:47
 * @Description 行为执行结果
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActionResult {

    /**
     * 行为名
     */
    private String actionStrategy;

    /**
     * 行为执行结果（true：执行完成）
     */
    private boolean actionResult;

    /**
     * 行为失败原因
     */
    private String actionFailReason;


    public static ActionResult success() {
        return ActionResult.builder().actionResult(true).build();
    }


    public static ActionResult fail(FailReasonEnum actionFailReason) {
        return ActionResult.builder().actionResult(false).actionFailReason(actionFailReason.getDesc()).build();
    }


    public static ActionResult skip(FailReasonEnum actionFailReason) {
        return ActionResult.builder().actionResult(true).actionFailReason(actionFailReason.getDesc()).build();
    }


}
