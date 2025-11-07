package com.qunar.marketing.resource.platform.common.model.resp;

import com.qunar.marketing.resource.platform.position.engine.strategy.gobrs.ExternalDependency.CrossCouponService;
import lombok.Data;

/**
 * 交叉券返回值
 * @author xiaokai.lin
 * @date 2025/1/8 17:09
 */
@Data
public class CrossPopResp {

    /**
     * 状态码
     */
    private Integer code;

    /**
     * 异常提示
     */
    private String msg;

    /**
     * 数据
     */
    private CrossPopData data;

    @Data
    public static class CrossPopData {

        /**
         * 展示数据
         */
        private CrossCouponService.ShowData showData;
    }

    @Data
    public static class ShowData {

        /**
         * 是否展示
         */
        private boolean displayHotelFlowOrderBanner;
    }
}
