package com.qunar.marketing.resource.platform.position.config;

import com.fasterxml.jackson.databind.JavaType;
import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.position.model.vo.FourGraphOneTextVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.MapUtils;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QConfig;

import java.util.Map;

/**
 * 四大金刚config图片替换文件
 * @author xiaokai.lin
 * @date 2024/5/29 15:08
 */
@Slf4j
@Component
public class LeftTwoYaokaCityConfig {

    public static Map<String, FourGraphOneTextVo> replaceCityMap = Maps.newConcurrentMap();

    @QConfig("left_two_yaoka_replace_city.json")
    private void onChange(String json) {
        try {
            JavaType javaType = JsonUtils.buildMapType(Map.class, String.class, FourGraphOneTextVo.class);
            Map<String, FourGraphOneTextVo> temp = JsonUtils.fromJson(json, javaType);
            if (MapUtils.isEmpty(temp)) {
                QMonitor.recordOne("left_two_yaoka_city_config_parse_error");
                return;
            }
            replaceCityMap = temp;
        } catch (Exception e) {
            log.error("left_two_yaoka_city_config_error, json:{}", json, e);
            QMonitor.recordOne("left_two_yaoka_city_config_error");
        }
    }
}
