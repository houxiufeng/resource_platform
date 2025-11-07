package com.qunar.marketing.resource.platform.position.model.dto;

import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class MaterialDashboardMqDto {
    private String resourceName;
    private String uid;
    private PositionStrategyContext.ResultInfo resultInfo;
}