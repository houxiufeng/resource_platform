package com.qunar.marketing.resource.platform.common.model.param;

import com.qunar.marketing.resource.platform.common.model.Cparam;
import lombok.Data;

/**
 * 机票低价接口参数
 * @author xiaokai.lin
 * @date 2025/1/8 11:08
 */
@Data
public class LowPriceFlightParam extends Cparam {

    /**
     * 用户名
     */
    private String un;

    /**
     * 出发地名称
     */
    private String depCityName;

    /**
     * 到达地名称
     */
    private String arrCityName;
}
