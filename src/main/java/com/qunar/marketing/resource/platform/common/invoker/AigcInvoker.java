package com.qunar.marketing.resource.platform.common.invoker;

import com.google.common.collect.ImmutableMap;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.market.util.MD5Utils;
import com.qunar.marketing.resource.platform.common.support.RedisManager;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;

/**
 * 上传到oss文件名 规则：时间-昵称-模板id-主标题-背景图id-副标题，文件名为md5（时间-昵称-模板id-主标题-背景图id-副标题）
 *
 * @author yunhe.wei
 */
@Slf4j
@Component
public class AigcInvoker {
    @Resource
    private RedisManager redisManager;

    @QMapConfig(value = "aigc.properties", key = "aigc_strategy_image_url_template", defaultValue = "https://qimgs.qunarzz.com/mkt_dmp_0001/%s.png")
    private String imageUrlTemplate;

    @QMapConfig(value = "aigc.properties", key = "aigc_strategy_image_url_cache_switch", defaultValue = "true")
    private static boolean cacheSwitch;

    @QMapConfig(value = "aigc.properties", key = "aigc_strategy_check_image_url_timeout", defaultValue = "200")
    private int checkTimeout;

    @QMapConfig(value = "aigc.properties", key = "aigc_strategy_image_url_cache_sec", defaultValue = "3600")
    private int cacheTime;


    public String getImage(AigcParam aigcParam) {
        try {
            // 参数校验
            if (StringUtils.isBlank(aigcParam.getTime()) || StringUtils.isBlank(aigcParam.getNickname()) || StringUtils.isBlank(aigcParam.getTemplateId()) || StringUtils.isBlank(aigcParam.getMainTitle())) {
                QMonitor.recordOne("aigc_param_error");
                return null;
            }

            StringBuilder imageUrlBuilder = new StringBuilder();
            imageUrlBuilder.append(aigcParam.getTime()).append("-");
            imageUrlBuilder.append(aigcParam.getNickname()).append("-");
            imageUrlBuilder.append(aigcParam.getTemplateId()).append("-");
            imageUrlBuilder.append(aigcParam.getMainTitle());
            if (StringUtils.isNotBlank(aigcParam.getBackgroundImageId())) {
                imageUrlBuilder.append("-").append(aigcParam.getBackgroundImageId());

            }
            if (StringUtils.isNotBlank(aigcParam.getSubtitle())) {
                imageUrlBuilder.append("-").append(aigcParam.getSubtitle());
            }
            String md5 = MD5Utils.md5(imageUrlBuilder.toString());
            String url = String.format(imageUrlTemplate, md5);
            String cacheImage = getCacheImage(md5, url);
            log.info("aigc_strategy_image_url, param:{}, imageUrl:{}", JsonUtils.toJson(aigcParam), cacheImage);
            return cacheImage;
        } catch (Exception exception) {
            QMonitor.recordOne("aigc_strategy_image_error");
            log.error("aigc_strategy_image_error,param:{}", JsonUtils.toJson(aigcParam), exception);
        }
        return null;
    }

    /**
     * 获取缓存的图片
     * @param key 缓存key
     * @param url 图片url
     * @return    图片url
     */
    public String getCacheImage(String key, String url) {
        // 从缓存中获取图片
        if (cacheSwitch && StringUtils.isNotBlank(redisManager.get(key))) {
            QMonitor.recordOne("aigc_strategy_check_image_get_by_cache");
            return redisManager.get(key);
        }
        // 校验url是否超时
        boolean checkRes = CommonUtils.checkExist(url, null, checkTimeout);
        log.info("aigc_strategy_check_image_url, imageUrl={}, checkRes={}", url, checkRes);
        QMonitor.recordOne("aigc_get_image_check", ImmutableMap.of("checkRes", checkRes ? "1" : "0"));
        // 图片校验不通过
        if (!checkRes) {
            return null;
        }
        // 图片校验通过缓存20s
        if (cacheSwitch) {
            redisManager.setex(key, cacheTime, url);
        }
        return url;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AigcParam {
        private String time;
        private String nickname;
        private String templateId;
        private String mainTitle;
        private String backgroundImageId;
        private String subtitle;
    }
}
