package com.qunar.marketing.resource.platform.position.engine.vo.yaoka;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Data
@NoArgsConstructor
@AllArgsConstructor
@ToString(callSuper = true)
public class LowPriceAreaDisplayCard {

    private LowPriceAreaCard lowPriceArea;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LowPriceAreaCard {

        private LeftCardVO leftCard;

        private RightCardVO rightCard;

    }


}
