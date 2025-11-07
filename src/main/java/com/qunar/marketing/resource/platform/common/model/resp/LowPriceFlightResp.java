package com.qunar.marketing.resource.platform.common.model.resp;

import lombok.Data;

/**
 * 机票低价接口返回值
 * @author xiaokai.lin
 * @date 2025/1/8 11:08
 */
@Data
public class LowPriceFlightResp {

    /**
     * 状态码
     */
    private Integer bsStatus;

    /**
     * 异常提示
     */
    private String errMsg;

    /**
     * 机票信息
     */
    private FlightInfo flightInfo;

    @Data
    public static class FlightInfo {

        /**
         * 价格
         */
        private Integer price;

        /**
         * 折扣
         */
        private String discount;
    }
}
