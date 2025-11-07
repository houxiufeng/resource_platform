package com.qunar.marketing.resource.platform.position.config;

import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.position.config.translator.IdentityServiceTranslator;
import com.qunar.marketing.resource.platform.position.service.identity.BaseIdentityService;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QConfigField;
import qunar.tc.qconfig.client.spring.QTableConfig;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 身份策略配置
 * @author xiaokai.lin
 * @date 2024/11/22 16:05
 */
@Slf4j
@Component
public class IdentityStrategyConfig {

    public static Map<String, String> identityEnumMap;

    public static LinkedHashMap<String, String> identityDescMap;

    public static Map<String, IdentityConfigItem> identityConfigMap;

    public static Map<String, BaseIdentityService> identityServiceMap;

    @Autowired
    public IdentityStrategyConfig(Map<String, BaseIdentityService> identityServiceMap) {
        IdentityStrategyConfig.identityServiceMap = identityServiceMap;
    }

    @QTableConfig("identity_strategy_config.t")
    private void onChange(List<IdentityConfigItem> config) throws Exception {
        try {
            LinkedHashMap<String, String> identityDescTemp = Maps.newLinkedHashMap();
            config.forEach(item -> identityDescTemp.put(item.getIdentityCode(), item.getIdentityDesc()));
            Map<String, IdentityConfigItem> identityConfigTemp = config.stream().collect(Collectors.toMap(IdentityConfigItem::getIdentityEnum, item -> item));
            Map<String, String> identityEnumTemp = config.stream().collect(Collectors.toMap(IdentityConfigItem::getIdentityCode, IdentityConfigItem::getIdentityEnum));
            identityDescMap = new LinkedHashMap<>(identityDescTemp);
            identityConfigMap = identityConfigTemp;
            identityEnumMap = identityEnumTemp;
        } catch (Exception e) {
            log.error("identity_strategy_config_parser_error, config:{}", JsonUtils.toJson(config), e);
            QMonitor.recordOne("identity_strategy_config_parser_error");
            throw e;
        }
    }

    @Data
    public static class IdentityConfigItem {

        /**
         * 身份枚举
         */
        private String identityEnum;

        /**
         * 身份code
         */
        private String identityCode;

        /**
         * 身份文案
         */
        private String identityDesc;

        /**
         * 身份判断实现类
         */
        @QConfigField(IdentityServiceTranslator.class)
        private BaseIdentityService identityService;
    }
}
