package com.qunar.marketing.resource.platform.position.config;

import com.fasterxml.jackson.databind.JavaType;
import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.position.model.dto.ContentConfigDTO;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QConfig;

import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * @Author zichengc.li
 * @Date 2024/1/19 11:30
 * @Description 随机素材库
 */
@Slf4j
@Component
public class ActivityMaterialGroupConfig {

    public static Random random = new Random();

    public static Map<String, List<ContentConfigDTO>> configMap = Maps.newConcurrentMap();


    @QConfig("activity_material_group.json")
    private void onChange(String json) {
        try {
            // 将JSON转换为Map<String, List<Object>>
            JavaType javaType = JsonUtils.buildMapType(Map.class, JsonUtils.buildType(String.class), JsonUtils.buildCollectionType(List.class, ContentConfigDTO.class));
            configMap = JsonUtils.fromJson(json, javaType);
        } catch (Exception e) {
            log.error("load_low_priced_calendar_config_error", e);
            QMonitor.recordOne("load_low_priced_calendar_config_error");
        }

    }


    public static ContentConfigDTO getRandomByKey(String key) {
        List<ContentConfigDTO> contentConfigDTOS = configMap.get(key);
        if (CollectionUtils.isEmpty(contentConfigDTOS)) {
            return null;
        }
        return contentConfigDTOS.get((int) (random.nextDouble() * contentConfigDTOS.size()));
    }


}
