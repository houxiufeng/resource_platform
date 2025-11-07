package com.qunar.marketing.resource.platform.engine.model;

import com.qunar.marketing.resource.platform.position.demo.ConditionModel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @Author zichengc.li
 * @Date 2024/12/20 19:13
 * @Description 行为配置内容
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActionContent {

    private String code;

    private List<ConditionModel> conditionList;


    @Data
    @NoArgsConstructor
    public static class ActionData {
        private String renderCode;
        private String renderValue;
    }

}
