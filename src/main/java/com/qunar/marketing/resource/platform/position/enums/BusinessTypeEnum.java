package com.qunar.marketing.resource.platform.position.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * @Author huihui.yan
 * @Date 2024/3/1
 * @Description
 */
@Getter
@AllArgsConstructor
public enum BusinessTypeEnum {
    ALL("all", "所有业务线"),
    IFLIGHT("iFlight","国际机票"),
    FLIGHT("flight","机票"),
    HOTEL("hotel","酒店"),
    IHOTEL("iHotel","国际酒店"),
    TRAIN("train","火车"),
    TICKET("ticket","门票"),
    TRAVEL("travel","度假"),
    BNB("bnb","民宿"),
    BUS("bus","汽车票"),
    CAR("car","用车"),
    ;
    private final String code;
    private final String desc;

    public static Map<String, String> getBizMap() {
        Map<String, String> result = new HashMap<>(BusinessTypeEnum.values().length);
        for (BusinessTypeEnum businessTypeEnum : BusinessTypeEnum.values()) {
            result.put(businessTypeEnum.name(), businessTypeEnum.getDesc());
        }
        return result;
    }

    public static String getDesc(String code) {
        return Arrays.stream(BusinessTypeEnum.values())
                .filter(businessTypeEnum -> businessTypeEnum.getCode().equalsIgnoreCase(code))
                .map(BusinessTypeEnum::getDesc)
                .findFirst()
                .orElse("");
    }
}
