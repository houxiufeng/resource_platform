package com.qunar.marketing.resource.platform.position.service.replace;

import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.UserIntentionDqInvoker;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.enums.ReplaceContentEnum;
import com.qunar.marketing.resource.platform.position.model.dto.ReplaceContentRequest;
import com.qunar.marketing.resource.platform.position.model.dto.UserIntentionResponse;
import com.qunar.marketing.resource.platform.position.model.vo.FourGraphOneTextVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Map;

import static com.qunar.marketing.resource.platform.position.config.LeftTwoYaokaCityConfig.replaceCityMap;


/**
 * @author yunhe.wei
 * APP四大金刚顶部标题不同业务线替换策略
 */
@Slf4j
@Service
public class YaoKaLeftTwoImageUrlCityReplaceStrategy extends ReplaceStrategy {

    @Resource
    private UserIntentionDqInvoker userIntentionDqInvoker;


    @Override
    public void buildRelationshipField(ReplaceContentRequest request) {
        try {
            // 查询意向城市
            UserRequestContext userRequestContext = request.getUserRequestContext();
            UserIntentionResponse.UserIntention userIntention = userIntentionDqInvoker.getUserIntention(userRequestContext, null);
            if (userIntention == null || StringUtils.isBlank(userIntention.getIntentionCity())) {
                log.info("config_replace_intention_city_is_null, un:{}", userRequestContext.getUserName());
                QMonitor.recordOne("config_replace_intention_city_is_null");
                return;
            }
            // 获取城市配置
            String city = userIntention.getIntentionCity();
            FourGraphOneTextVo cityContent = replaceCityMap.get(city);
            if (cityContent == null) {
                log.info("config_replace_city_content_blank, city:{}", city);
                QMonitor.recordOne("config_replace_city_content_blank");
                return;
            }
            // 替换素材字段
            Map<ReplaceContentEnum, String> newReplaceContentMap = Maps.newHashMap();
            String imageUrl = cityContent.getImageUrl();
            if (StringUtils.isNotBlank(imageUrl)) {
                newReplaceContentMap.put(ReplaceContentEnum.IMAGE_URL, imageUrl);
            }
            String hideUrl = cityContent.getHideUrl();
            if (StringUtils.isNotBlank(hideUrl)) {
                newReplaceContentMap.put(ReplaceContentEnum.HIDE_URL, hideUrl);
            }
            request.setReplaceContentMap(newReplaceContentMap);
        } catch (Exception e) {
            log.error("yaoka_city_config_replace_strategy_error request:{}", JsonUtils.toJson(request), e);
            QMonitor.recordOne("yaoka_city_config_replace_strategy_error");
        }
    }

    @Override
    public String getImageUrl(ReplaceContentRequest request) {
        Map<ReplaceContentEnum, String> replaceContentMap = request.getReplaceContentMap();
        if (replaceContentMap != null) {
            return replaceContentMap.get(ReplaceContentEnum.IMAGE_URL);
        }
        return null;
    }

    @Override
    public String getHideUrl(ReplaceContentRequest request) {
        Map<ReplaceContentEnum, String> replaceContentMap = request.getReplaceContentMap();
        if (replaceContentMap != null) {
            return replaceContentMap.get(ReplaceContentEnum.HIDE_URL);
        }
        return null;
    }
}
