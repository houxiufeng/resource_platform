package com.qunar.marketing.resource.platform.position.model.dto;

import java.util.List;

import lombok.Data;

/**
 * @author leileil.zhang
 */
@Data
public class TrainNewUserWelfareDto {

    /**
     * 响应业务头
     */
    private ResponseBizHead responseBizHead;

    /**
     * 权益集合
     */
    private List<ActivityPrivilegeDTO> activityPrivilegeList;

    @Data
    public static class ActivityPrivilegeDTO {
        /**
         * 权益类型
         * TRAIN_REDUCE_COUPON 火车立减券
         * NEW_USER_PLUS_COUPON 新客膨胀券
         * GRAB_HELP_PACKAGE 抢票加速包
         */
        private String privilegeType;

        /**
         * 权益名称
         */
        private String privilegeName;
        /**
         * 金额
         */
        private String amount;
        /**
         * 权益描述
         */
        private String privilegeDesc;

        /**
         * 权益描述
         */
        private String privilegeSimpleDesc;

    }

    @Data
    public static class ResponseBizHead {

        private Integer code;

        private String message;

        private Boolean succuss;

    }
}
