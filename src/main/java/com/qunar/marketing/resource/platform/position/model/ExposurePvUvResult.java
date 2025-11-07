package com.qunar.marketing.resource.platform.position.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 聚合查询es的 pv uv 结果
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExposurePvUvResult {
    /**
     * 曝光pv
     */
    private Long pv;
    /**
     * 曝光uv
     */
    private Long uv;

}
