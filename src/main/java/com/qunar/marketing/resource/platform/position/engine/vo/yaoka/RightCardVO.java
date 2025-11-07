package com.qunar.marketing.resource.platform.position.engine.vo.yaoka;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RightCardVO {
    private String bgUrl;
    private BaseOperationVO rightFirst;
    private CarouselImgVO rightSecond;
}
