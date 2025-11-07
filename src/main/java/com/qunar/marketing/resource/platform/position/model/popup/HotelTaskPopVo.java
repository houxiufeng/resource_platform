package com.qunar.marketing.resource.platform.position.model.popup;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class HotelTaskPopVo extends BasePopInfo{

    private String iconUrl;
    private Integer day;
    private BigDecimal money;
}
