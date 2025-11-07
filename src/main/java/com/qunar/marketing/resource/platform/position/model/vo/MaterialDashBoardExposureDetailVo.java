package com.qunar.marketing.resource.platform.position.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MaterialDashBoardExposureDetailVo {
    private Long strategyId;
    private String type;
    private Integer version;
    /**
     * 折线图x轴数据
     */
    private List<String> xData;
    /**
     * 折线图y轴数据
     */
    private List<Long> yData;
}
