package com.qunar.marketing.resource.platform.position.demo;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

import java.util.List;

/**
 * 行为配置
 * @author xiaokai.lin
 * @date 2025/1/17 13:05
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ActionExpression {

    /**
     * 行为code
     */
    private String code;

    /**
     * 配置列表
     */
    private List<ConditionModel> conditionList;
}
