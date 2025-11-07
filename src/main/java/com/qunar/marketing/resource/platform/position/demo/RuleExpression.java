package com.qunar.marketing.resource.platform.position.demo;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.util.List;

/**
 * 规则配置
 *
 * @author xiaokai.lin
 * @date 2025/1/17 11:18
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RuleExpression {

    /**
     * 逻辑运算符
     */
    private String rel;

    /**
     * 规则名
     */
    private String name;

    /**
     * 规则编码
     */
    private String code;

    /**
     * 子节点
     */
    private List<RuleExpression> ruleExpressions;

    /**
     * 配置列表
     */
    private List<ConditionModel> conditionList;
}
