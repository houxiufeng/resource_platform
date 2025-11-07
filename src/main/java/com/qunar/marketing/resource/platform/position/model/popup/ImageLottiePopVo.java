package com.qunar.marketing.resource.platform.position.model.popup;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ImageLottiePopVo extends BasePopInfo{
    private Integer imageWidth;
    private Integer imageHeight;
    private Integer lottieWidth;
    private Integer lottieHeight;
    private Integer waitTimeMill;
    private Integer timeoutMill;
    private String lottieZip;
}
