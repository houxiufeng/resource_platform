package com.qunar.marketing.resource.platform.position.model.vo;

import com.qunar.marketing.resource.platform.position.model.CustomColumn;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MaterialDashBoardListVo {
    /**
     * 总数
     */
    private Integer totalCount;
    /**
     * 数据列
     */
    private List<MaterialDashBoardVo> materialDashBoardVoList;
    /**
     * 自定义表头列
     */
    private List<CustomColumn> customColumnList;
}

