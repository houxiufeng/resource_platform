package com.qunar.marketing.resource.platform.position.model.vo;

import lombok.Data;

/**
 * 火车新权益券
 * @author leileil.zhang
 */
@Data
public class TrainNewUserWelfareCouponVo extends ContentCommonConfigVo {

    /**
     * TRAIN_REDUCE_COUPON 火车立减券
     * NEW_USER_PLUS_COUPON 新客膨胀券
     * GRAB_HELP_PACKAGE 抢票加速包
     */
    private String privilegeType;

    /**
     * 优惠券名称
     */
    private String name;

    /**
     * 优惠券金额
     */
    private String amount;

    /**
     * 权益描述
     */
    private String desc;

    /**
     * 权益简述
     */
    private String simpleDesc;

}
