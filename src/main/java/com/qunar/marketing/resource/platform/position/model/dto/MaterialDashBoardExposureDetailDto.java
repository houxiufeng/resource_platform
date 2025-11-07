package com.qunar.marketing.resource.platform.position.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MaterialDashBoardExposureDetailDto {
    /**
     * 折线图x轴数据
     */
    private List<String> xData;
    /**
     * 折线图y轴数据
     */
    private List<Long> yData;
}
