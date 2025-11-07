package com.qunar.marketing.resource.platform.position.config;

import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QConfig;

import java.util.Map;

/**
 * @Author zichengc.li
 * @Date 2024/3/27 17:39
 * @Description 用户意向城市替换配置
 */
@Slf4j
@Component
public class RightTwoIntentionCityConfig {

    private static Map<String, RightTwoIntentionCity> configMap = Maps.newConcurrentMap();


    @QConfig("right_two_position_intention_city.json")
    private void onChange(String json) {
        try {
            configMap = JsonUtils.fromJson(json, JsonUtils.buildMapType(Map.class, String.class, RightTwoIntentionCity.class));
        } catch (Exception e) {
            log.error("load_intention_city_replace_config_error, json={}", json, e);
            QMonitor.recordOne("load_intention_city_replace_config_error");
        }
    }


    /**
     * 根据城市获取配置
     *
     * @param city
     * @return
     */
    public static RightTwoIntentionCity getByCity(String city) {
        if (StringUtils.isEmpty(city)) {
            return null;
        }
        return configMap.get(city);
    }


    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RightTwoIntentionCity {
        /**
         * 主标题
         */
        private String mainTitleUrl;
        /**
         * 图片url
         */
        private String imageUrl;
        /**
         * 副标题
         */
        private String subTitle;
        /**
         * 跳转url
         */
        private String jumpUrl;
        /**
         * 顶部标题url
         */
        private String topTitleUrl;
        /**
         * 遮盖图url
         */
        private String hideUrl;
    }


}
