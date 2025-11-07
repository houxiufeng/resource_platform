package com.qunar.marketing.resource.platform.manager.model.option;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 规则/行为vo
 * @Author zichengc.li
 * @Date 2025/1/3 15:23
 * @Description
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RuleActionVo {

    /**
     * 规则模型
     */
    private RuleModel ruleOptionModel;

    /**
     * 行为模型
     */
    private ActionModel actionOptionModel;
}
