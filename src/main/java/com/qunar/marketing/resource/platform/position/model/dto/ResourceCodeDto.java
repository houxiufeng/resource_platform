package com.qunar.marketing.resource.platform.position.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @Author huihui.yan
 * @Date 2024/11/20
 * @Description
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResourceCodeDto {

    private Long id;

    private String code;

    private String name;
}
