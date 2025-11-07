package com.qunar.marketing.resource.platform.manager.model.option;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 行为-数据模型
 * @Author zichengc.li
 * @Date 2025/1/3 15:18
 * @Description
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ActionModel {

    /**
     * 行为选项
     */
    private List<LabelModel> actionOptions;

    /**
     * 行为模型
     */
    private List<ActionModels> actionModels;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ActionModels {

        /**
         * 行为code
         */
        private String code;

        /**
         * 渲染模型
         */
        private List<RenderModel> configModel;
    }
}
