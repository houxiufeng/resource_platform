package com.qunar.marketing.resource.platform.position.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MaterialDashBoardQueryDataDto {
    /**
     * 总数
     */
    private Integer totalCount;
    /**
     * 数据列
     */
    private List<MaterialDashboardEsDto> materialDashboardEsDtoList;
}
