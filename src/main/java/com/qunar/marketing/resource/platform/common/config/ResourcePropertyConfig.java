package com.qunar.marketing.resource.platform.common.config;

import lombok.Getter;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QMapConfig;

import java.util.Map;
import java.util.Set;

/**
 * 通用的属性配置
 */

@Component
public class ResourcePropertyConfig {

    @QMapConfig(value = "resource.properties", key = "head_check_timeout", defaultValue = "200")
    @Getter
    private static int headCheckTimeout;
    /**
     * 获取用户最大券金额请求业务线映射map
     */
    @QMapConfig(value = "invoker.properties", key = "coupon_max_amount_biz_map", defaultValue = "FLIGHT:flight;TRAIN:train;TICKET:ticket;HOTEL:hotel")
    @Getter
    public static Map<String, String> bizMap;
    /**
     * 业务线类型
     */
    @QMapConfig(value = "resource.properties", key = "user_intention_biz_line", defaultValue = "ALL:所有业务线;IFLIGHT:国际机票;FLIGHT:国内机票;IHOTEL:国际酒店;HOTEL:国内酒店;TRAIN:火车;TRAVEL:度假;TICKET:门票;BNB:民宿")
    @Getter
    public static Map<String, String> bizLineMap;

    /**
     * <活动code:fromPage>
     */
    @QMapConfig(value = "resource.properties", key = "from_page_map", defaultValue = "")
    @Getter
    public static Map<String, String> fromPageMap;
    /**
     * <活动code:ingestor>
     */
    @QMapConfig(value = "resource.properties", key = "ingestor_map", defaultValue = "iFlightHotelJx:saveMoneyTaskIngestor")
    @Getter
    public static Map<String, String> ingestorMap;

    @QMapConfig(value = "resource.properties", key = "group_item_timeout", defaultValue = "1000")
    public static Long groupItemTimeout;

    @QMapConfig(value = "resource.properties", key = "allowdMissingCodes", defaultValue = "kingkong_promotion,myPop,myFloat")
    public static Set<String> allowdMissingCodes;

    @QMapConfig(value = "resource.properties", key = "financial.ares.merchantCode", defaultValue = "UserCenterJK002")
    @Getter
    private static String financialAresMerchantCode;
    @QMapConfig(value = "resource.properties", key = "financial.ares.busiTypeId", defaultValue = "UserCenter")
    @Getter
    private static String financialAresBusiTypeId;
    @QMapConfig(value = "resource.properties", key = "financial.ares.version", defaultValue = "20150808")
    @Getter
    private static String financialAresVersion;
    @QMapConfig(value = "resource.properties", key = "loopCountExpireSeconds", defaultValue = "86400")
    public static Integer loopCountExpireSeconds;


    /**
     * 获取用户最大券金额请求业务线映射map
     */
    @QMapConfig(value = "invoker.properties", key = "all_business_type", defaultValue = "国内机票:flight;国际机票:i_flight;国内酒店:hotel;国际酒店:i_hotel;火车:train;门票:ticket;度假:travel;民宿:bnb;市场:market")
    @Getter
    public static Map<String, String> businessTypeMap;

    @QMapConfig(value = "resource.properties", key = "qtSwitch", defaultValue = "true")
    public static boolean qtSwitch;

    @QMapConfig(value = "resource.properties", key = "fsSwitch", defaultValue = "true")
    public static boolean fsSwitch;

}
