package com.qunar.marketing.resource.platform.position.config;

import com.fasterxml.jackson.databind.JavaType;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.position.model.dto.ReplaceStrategyOptionDTO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QConfig;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.SPLITTER_COMMA;

/**
 * @Author zichengc.li
 * @Date 2024/3/25 17:04
 * @Description
 */
@Slf4j
@Component
public class ReplaceStrategyOptionConfig {


    private static Map<String, List<ReplaceStrategyOption>> replaceStrategyMap = Maps.newConcurrentMap();


    @QConfig("position_replace_strategy_option.json")
    private void onChange(String json) {
        try {
            JavaType javaType = JsonUtils.buildMapType(Map.class, JsonUtils.buildType(String.class), JsonUtils.buildCollectionType(List.class, ReplaceStrategyOption.class));
            replaceStrategyMap = JsonUtils.fromJson(json, javaType);
        } catch (Exception e) {
            log.error("position_replace_strategy_option_load_error, json={}", json, e);
            QMonitor.recordOne("position_replace_strategy_option_load_error");
        }
    }


    /**
     * 根据resourceCode和字段，获取字段对应的策略列表
     */
    public static List<ReplaceStrategyOptionDTO.Strategy> getByResourceCodeAndField(String resourceCode, String field) {
        List<ReplaceStrategyOptionDTO.Strategy> list = Lists.newArrayList();
        if (replaceStrategyMap.get(resourceCode) != null) {
            for (ReplaceStrategyOption option : replaceStrategyMap.get(resourceCode)) {
                if (option.getFields().contains(field)) {
                    list.add(ReplaceStrategyOptionDTO.Strategy.builder().name(option.getName()).strategy(option.getStrategy()).build());
                }
            }
        }
        return list;
    }

    /**
     * 根据资源位code和策略名获取替换字段
     * @param code     资源位code
     * @param strategy 替换策略
     * @return         替换策略列表
     */
    public static List<String> getFieldsByCodeAndStrategy(String code, String strategy) {
        List<ReplaceStrategyOption> replaceStrategyOptions = replaceStrategyMap.get(code);
        if (CollectionUtils.isEmpty(replaceStrategyOptions)) {
            log.error("replace_strategy_options_empty, code={}, strategy={}", code, strategy);
            return null;
        }
        ReplaceStrategyOption replaceStrategyOption = replaceStrategyOptions.stream().filter(item ->
                item.getStrategy().equals(strategy)).findFirst().orElse(null);
        return Optional.ofNullable(replaceStrategyOption).map(item ->
                SPLITTER_COMMA.splitToList(item.getFields())).orElse(null);
    }


    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ReplaceStrategyOption {
        private String fields;
        private String name;
        private String strategy;
    }


}
