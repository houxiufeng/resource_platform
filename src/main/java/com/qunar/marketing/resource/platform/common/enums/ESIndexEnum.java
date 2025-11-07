package com.qunar.marketing.resource.platform.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ESIndexEnum {

    //素材上线状态看板索引
    MATERIAL_DASHBOARD("material_dashboard_es_index",  "material_dashboard");
    /**
     * es索引前缀
     */
    private final String indexName;
    /**
     * 业务类型
     */
    private final String biz;

}
