package com.qunar.marketing.resource.platform.position.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @Author zichengc.li
 * @Date 2024/3/25 17:28
 * @Description
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReplaceStrategyOptionDTO {

    private String field;

    private List<Strategy> strategyOptions;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Strategy {
        private String name;
        private String strategy;
    }

}
