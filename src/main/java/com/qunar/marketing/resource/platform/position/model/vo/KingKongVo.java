package com.qunar.marketing.resource.platform.position.model.vo;

import lombok.Data;

import java.util.List;

@Data
public class KingKongVo<T extends KingKongData>{
    /**
     * 金刚位特殊需要
     */
    private String templateId;
    /**
     * 素材数据
     */
    private T dataSource;

}
