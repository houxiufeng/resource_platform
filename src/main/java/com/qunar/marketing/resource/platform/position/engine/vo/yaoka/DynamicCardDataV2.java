package com.qunar.marketing.resource.platform.position.engine.vo.yaoka;

import lombok.Data;

@Data
public class DynamicCardDataV2 <T>{
    private String templateId;
    private T dataSource;

}
