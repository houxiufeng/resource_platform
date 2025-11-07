package com.qunar.marketing.resource.platform.position.config;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QConfig;
import qunar.tc.qconfig.client.spring.QConfigField;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @Author zichengc.li
 * @Date 2024/1/19 11:30
 * @Description 随机素材库
 */
@Slf4j
@Component
public class ResourceReplaceContentConfig {


    public static Map<String, ResourceReplace> resourceReplaceMap;

    @QConfig("resource_replace_content.json")
    private void onChange(String json) {
        List<ResourceReplace> resourceReplaces = JsonUtils.fromJson(json, JsonUtils.buildCollectionType(List.class, ResourceReplace.class));
        // <resourceCode+"_"+biz,ResourceReplace>
        resourceReplaceMap = resourceReplaces.stream().collect(Collectors.toMap(s -> s.getResourceCode() + "_" + s.getBiz(), s -> s));
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ResourceReplace {
        private String biz;
        private String resourceCode;
        private String mainTitlePrefix;
        private String mainTitleSuffix;
        private String subTitlePrefix;
        private String subTitleSuffix;
        private List<String> intendedCities;
    }

    public static ResourceReplace getResourceReplace(String resourceCode, String biz) {
        ResourceReplace resourceReplace = resourceReplaceMap.get(resourceCode + "_" + biz);
        if (resourceReplace == null) {
            log.info("resource_replace_content_config_error biz:{},resourceCode:{}", biz, resourceCode);
            QMonitor.recordOne("resource_replace_content_config_error");
        }

        return resourceReplace;
    }

}
