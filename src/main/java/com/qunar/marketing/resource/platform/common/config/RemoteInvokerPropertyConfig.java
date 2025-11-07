package com.qunar.marketing.resource.platform.common.config;

import lombok.Getter;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QMapConfig;

/**
 * 远程调用属性配置
 */

@Component
public class RemoteInvokerPropertyConfig {

    @QMapConfig(value = "invoker.properties", key = "financialAresRealNameUrl", defaultValue = "https://noahk-pay.beta.qunar.com/ares/api/user/queryUserInfo")
    @Getter
    private static String financialAresRealNameUrl;
    @QMapConfig(value = "invoker.properties", key = "messageRecognitionUrl", defaultValue = "http://u-heracles.public-urouter-jizhun.inner3.beta.qunar.com/api/scenes/identify")
    @Getter
    private static String messageRecognitionUrl;
    @QMapConfig(value = "invoker.properties", key = "freqGetlimitUrl", defaultValue = "http://u-apollonis.public-urouter-jizhun.inner3.beta.qunar.com/corp/freq/getLimit")
    @Getter
    private static String freqGetlimitUrl;
    @QMapConfig(value = "invoker.properties", key = "freqRecordpopUrl", defaultValue = "http://u-apollonis.public-urouter-jizhun.inner3.beta.qunar.com/corp/freq/recordPop")
    @Getter
    private static String freqRecordpopUrl;
    @QMapConfig(value = "invoker.properties", key = "financialAresSignKey", defaultValue = "21D215F028799F2893CFEBB4230CD7F5")
    @Getter
    private static String financialAresSignKey;

    @QMapConfig(value = "invoker.properties", key = "financial_real_name_timeout", defaultValue = "700")
    @Getter
    private static long financialAresRealNameTimeout;
    @QMapConfig(value = "invoker.properties", key = "shake_pop_timeout", defaultValue = "700")
    @Getter
    private static long shakePopTimeout;
    @QMapConfig(value = "invoker.properties", key = "freq_get_limit_timeout", defaultValue = "700")
    @Getter
    private static long freqGetLimitTimeout;
    @QMapConfig(value = "invoker.properties", key = "freq_record_pop_timeout", defaultValue = "700")
    @Getter
    private static long freqRecordPopTimeout;

    @QMapConfig(value = "resource.properties", key = "financial.ares.merchantCode", defaultValue = "UserCenterJK002")
    @Getter
    private static String financialAresMerchantCode;
    @QMapConfig(value = "resource.properties", key = "financial.ares.busiTypeId", defaultValue = "UserCenter")
    @Getter
    private static String financialAresBusiTypeId;
    @QMapConfig(value = "resource.properties", key = "financial.ares.version", defaultValue = "20150808")
    @Getter
    private static String financialAresVersion;
    public static final String POPUP_VERSION = "5.0";

}
