package com.qunar.marketing.resource.platform.engine.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @Author zichengc.li
 * @Date 2024/12/16 11:05
 * @Description 失败原因枚举
 */
@Getter
@AllArgsConstructor
public enum FailReasonEnum {

    PARAM_ILLEGAL("paramIllegal", "参数非法"),
    PARAM_MISSING("paramMissing", "参数缺失"),
    USER_NAME_EMPTY("userNameEmpty", "用户名为空"),
    USER_ID_EMPTY("userIdEmpty", "用户ID为空"),
    UUID_EMPTY("uuidEmpty", "uuid为空"),
    MATERIAL_EMPTY("materialEmpty", "素材为空"),
    RESULT_EMPTY("resultEmpty", "返回为空"),
    RESULT_FIELDS_MISSING("resultFieldsMissing", "返回结果字段缺失"),
    ACTION_EMPTY("actionEmpty", "行为为空"),
    RESULT_FAIL("resultFail", "返回失败"),
    IDENTITY_MISSED("identityMissed", "未命中身份"),
    EXPIRE_MISSED("expireMissed", "未命中实验"),
    TAGGER_MISSED("taggerMissed", "未命中标签"),
    CHECK_NO_PASS("checkNoPass", "未通过校验"),
    IDENTITY_ORDINARY("identityOrdinary", "普通用户身份"),
    ACTIVITY_FILTER("activityFilter", "活动过滤"),
    FREQUENCY_FILTER("frequencyFilter", "频控过滤"),
    ENUM_GET_NULL("enumGetNull", "枚举获取为空"),
    STRATEGY_GET_NULL("strategyGetNull", "策略获取为空"),
    CONFIG_GET_NULL("configGetNull", "配置获取为空"),
    CONFIG_SET_ERROR("configSetError", "策略配置错误"),
    INTENTION_QUERY_EMPTY("intentionQueryEmpty", "意图查询为空"),
    BIZ_LINE_EMPTY("bizLineEmpty", "业务线为空"),
    GIFT_ID_EMPTY("giftIdEmpty", "礼包ID为空"),
    USER_HISTORY_NOT_PASS("userHistoryNotPass", "用户历史行为校验未通过"),
    MISSING_LGT_LAT("missingLgtLat", "经纬度缺失"),
    CITY_GET_NULL("cityGetNull", "城市获取为空"),
    APPLET_BIZ_COUPON_INFO_NULL("appletBizCouponInfoNull", "小程序券信息为空"),
    LOCATION_CITY_MISSED("locationCityMissed", "未命中城市定位"),
    APP_RELEASE("appRelease", "app发版"),
    POP_LIMIT("popLimit", "弹框限制"),
    APOLLO_GROUP_CONDITION_NOT_MATCH("apolloGroupConditionNotMatch", "apollo分组条件未命中"),
    INVALID_STATUS("invalidStatus", "无效的状态值"),
    USER_LOGIN("userLogin", "用户已登陆"),
    AUTH_RANK_CHECK_NOT_PASS("authRankCheckNotPass", "等级校验未通过"),
    DATA_NOT_MATCH("dataNotMatch", "数据不匹配"),
    CREDIT_GRANT_NOT_MATCH("creditGrantNotMatch", "授信单不匹配"),
    COUPON_HANDLER_MISSING("couponHandlerMissing", "券处理器缺失"),
    EXECUTE_ERROR("executeError", "处理异常"),
    KEYWORD_MISSED("keywordMissed", "关键词配置未命中"),
    LAUNCH_CITY_MISSED("launchCityMissed", "投放城市策略未命中"),

    FLIGHT_CABIN_TYPE_MISSED("flightCabinTypeMissed", "机票意图舱位未命中"),
    FLIGHT_TRAVEL_TYPE_MISSED("flightTravelTypeMissed", "机票意图出行类型未命中"),
    FLIGHT_PRICE_MISSED("flightPriceMissed", "机票意图价格未命中"),
    HOTEL_STAR_MISSED("hotelStarMissed", "酒店意图星级未命中"),
    LIFE_CYCLE_MISSED("lifeCycleMissed", "生命周期策略未命中"),
    OPERATOR_NOT_MATCH("operatorNotMatch", "操作符不匹配"),
    RICE_SENSITIVITY_MISSED("priceSensitivityMissed", "价格敏感度策略未命中"),
    REQUIREMENT_PHASE_MISSED("requirementPhaseMissed", "需求周期策略未命中"),
    SCENE_TYPE_MISSED("sceneTypeMissed", "出行场景类型未命中"),
    SCENE_SECOND_TYPE_MISSED("sceneSecondTypeMissed", "出行场景二级类型未命中"),
    TICKET_TYPE_MISSED("ticketTypeMissed", "门票意图未命中"),
    TRAIN_TYPE_MISSED("trainTypeMissed", "火车意图未命中"),

    ;

    public final String code;

    public final String desc;

}
