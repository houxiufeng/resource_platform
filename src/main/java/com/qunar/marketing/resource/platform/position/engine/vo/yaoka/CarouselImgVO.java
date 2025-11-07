package com.qunar.marketing.resource.platform.position.engine.vo.yaoka;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CarouselImgVO {

    private String titleUrl;
    private List<BaseOperationVO> banners;
}
