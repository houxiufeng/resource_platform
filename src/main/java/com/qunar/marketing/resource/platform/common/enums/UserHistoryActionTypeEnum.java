package com.qunar.marketing.resource.platform.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @Author huihui.yan
 * @Date 2024/2/29
 * @Description 用户站内行为类型枚举
 */
@Getter
@AllArgsConstructor
public enum UserHistoryActionTypeEnum {
    SEARCH("L页搜索"),
    CLICK("D页点击"),
    BOOK("预订"),
    ORDER("下单"),
    FAVORITES("收藏"),
    CLICK_COMMENT("点击评论"),
    CLICK_DISTANCE("点击距离"),
    CLICK_FAVOURITE("点击收藏"),
    CLICK_IMAGE("点击图片"),
    CLICK_PRICE("点击价格"),
    CLICK_SHARE("点击分享"),
    CLICK_FILTER("点击筛选"),
    STAY_TIME("停留时间"),
    QAV_SEARCH("QAV搜索"),
    QAV_LIST_CLICK_CARD("QAV列表点击卡片"),
    QAV_OTA_CLICK_CARD("QAV OTA点击卡片"),
    QAV_ORDER("QAV下单");

    private final String desc;


    public static UserHistoryActionTypeEnum getEnumByName(String name) {
        for (UserHistoryActionTypeEnum value : UserHistoryActionTypeEnum.values()) {
            if (value.name().equalsIgnoreCase(name)) {
                return value;
            }
        }
        return null;
    }
}
