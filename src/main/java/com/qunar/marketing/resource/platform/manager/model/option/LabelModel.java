package com.qunar.marketing.resource.platform.manager.model.option;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 标签模型
 * @author xiaokai.lin
 * @date 2025/1/16 10:49
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LabelModel {

    /**
     * 标签名
     */
    private String label;

    /**
     * 标签值
     */
    private String value;

    /**
     *
     */
    private boolean multiSelect;
}
