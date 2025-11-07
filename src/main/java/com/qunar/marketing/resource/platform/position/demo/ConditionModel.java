package com.qunar.marketing.resource.platform.position.demo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 规则/行为配置模型
 *
 * @author xiaokai.lin
 * @date 2025/1/17 13:20
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConditionModel {

    /**
     * 配置key
     */
    private String configKey;

    /**
     * 配置类型
     */
    private String configType;

    /**
     * 逻辑运算符
     */
    private String operator;

    /**
     * 规则值
     */
    private String value;

}
