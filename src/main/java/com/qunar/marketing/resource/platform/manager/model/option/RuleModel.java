package com.qunar.marketing.resource.platform.manager.model.option;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 规则数据模型
 * @Author zichengc.li
 * @Date 2025/1/3 15:01
 * @Desc <a href="https://hf7l9aiqzx.feishu.cn/wiki/YZCQwVlP0irmzIk2pF8cMT9cnib">...</a>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RuleModel {

    /**
     * 规则选项
     */
    private List<OptionModel> ruleOptions;

    /**
     * 规则模型
     */
    private List<RuleModels> ruleModels;


    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RuleModels {

        /**
         * 规则code
         */
        private String code;

        /**
         * 渲染模型
         */
        private List<RenderModel> configModel;
    }
}
