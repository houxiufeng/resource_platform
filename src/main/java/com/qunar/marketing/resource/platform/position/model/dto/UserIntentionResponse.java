package com.qunar.marketing.resource.platform.position.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @Author zichengc.li
 * @Date 2024/3/5 10:31
 * @Description
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserIntentionResponse {

    private int code;

    private String message;

    private UserIntention data;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UserIntention {
        private String userName;
        private String sourceType;
        private String channel;
        private String intentionBiz;
        private String intentionCity;
        private String intentionCityLevel;
        /**
         * 出发城市
         */
        private String fromCity;
        private String intentionInterestPoints;
    }

}
