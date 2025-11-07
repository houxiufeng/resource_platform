package com.qunar.marketing.resource.platform.position.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @Author huihui.yan
 * @Date 2024/10/29
 * @Description
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProvinceCityMappingVO {

    private List<ProvinceVO> cityList;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProvinceVO {
        private String title;
        private String value;

        private String key;

        private List<CityVO> children;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CityVO {
        private String title;
        private String value;

        private String key;
    }
}
