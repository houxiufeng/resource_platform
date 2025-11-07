package com.qunar.marketing.resource.platform.position.engine.vo.yaoka;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Data
@ToString(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class BaseOperationVO extends DynamicCardDataV2{

    private String titleUrl;
    private String subTitle;
}
