package com.qunar.marketing.resource.platform.position.config;

import com.fasterxml.jackson.databind.JavaType;
import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QConfig;

import java.util.Map;

/**
 * 火车banner底图尺寸配置
 * @author xiaokai.lin
 * @date 2024/6/17 20:08
 */
@Slf4j
@Component
public class TrainBannerSizeConfig {

    public static Map<String, BannerSize> trainBannerSizeMap = Maps.newConcurrentMap();

    @QConfig("train_banner_size.json")
    private void onChange(String json) {
        try {
            JavaType javaType = JsonUtils.buildMapType(Map.class, String.class, BannerSize.class);
            Map<String, BannerSize> temp = JsonUtils.fromJson(json, javaType);
            if (MapUtils.isEmpty(temp)) {
                log.error("train_banner_size_config_parse_error, json:{}", json);
                QMonitor.recordOne("train_banner_size_config_parse_error");
                return;
            }
            trainBannerSizeMap = temp;
        } catch (Exception e) {
            log.error("train_banner_size_config_parse_error, json:{}", json, e);
            QMonitor.recordOne("train_banner_size_config_parse_error");
        }
    }

    public static BannerSize getBannerSize(String activityCode) {
        // 判断活动code是否存在
        TrainBannerSizeConfig.BannerSize bannerSize = trainBannerSizeMap.get(activityCode);
        if (bannerSize == null) {
            log.error("train_banner_size_config_code_absent, code:{}", activityCode);
            QMonitor.recordOne("train_banner_size_config_code_absent");
            return null;
        }
        // 判断配置的字段是否有值
        String imageSize = bannerSize.getImageSize();
        String fringeImageSize = bannerSize.getFringeImageSize();
        String islandImageSize = bannerSize.getIslandImageSize();
        if (StringUtils.isAnyBlank(imageSize, fringeImageSize, islandImageSize)) {
            log.error("train_banner_size_config_field_have_blank, code:{}", activityCode);
            QMonitor.recordOne("train_banner_size_config_field_have_blank");
            return null;
        }
        return bannerSize;
    }

    @Data
    public static class BannerSize {

        /**
         * 普通底图
         */
        private String imageSize;

        /**
         * 刘海屏底图
         */
        private String fringeImageSize;

        /**
         * 灵动岛底图
         */
        private String islandImageSize;
    }
}
