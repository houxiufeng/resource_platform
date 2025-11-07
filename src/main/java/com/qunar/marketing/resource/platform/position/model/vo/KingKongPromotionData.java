package com.qunar.marketing.resource.platform.position.model.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class KingKongPromotionData extends KingKongData{
    private String bgUrl;
    private String jumpUrl;
    private String lottieUrl;
    private String resourceActivityCode;
    /*大屏宽高比*/
    private String wideScreenRatio;
}
