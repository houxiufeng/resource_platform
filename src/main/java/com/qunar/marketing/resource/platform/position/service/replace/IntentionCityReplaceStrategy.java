package com.qunar.marketing.resource.platform.position.service.replace;

import com.google.common.collect.ImmutableMap;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.UserIntentionDqInvoker;
import com.qunar.marketing.resource.platform.common.model.BParam;
import com.qunar.marketing.resource.platform.position.config.RightTwoIntentionCityConfig;
import com.qunar.marketing.resource.platform.position.enums.ReplaceContentEnum;
import com.qunar.marketing.resource.platform.position.model.dto.ReplaceContentRequest;
import com.qunar.marketing.resource.platform.position.model.dto.UserIntentionResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Objects;
import java.util.Optional;

/**
 * @Author zichengc.li
 * @Date 2024/3/26 19:52
 * @Description 用户意向城市替换策略
 */
@Slf4j
@Service
public class IntentionCityReplaceStrategy extends ReplaceStrategy {

    @Resource
    private UserIntentionDqInvoker userIntentionDqInvoker;



    @Override
    public void buildRelationshipField(ReplaceContentRequest request) {
        // 获取用户意图
        UserIntentionResponse.UserIntention userIntentionInfo = userIntentionDqInvoker.getUserIntention(request.getUserRequestContext(), null);
        // 意图城市为空，则取用户当前定位城市
        String intentionCity = Objects.nonNull(userIntentionInfo) && StringUtils.isNotEmpty(userIntentionInfo.getIntentionCity())
                ? userIntentionInfo.getIntentionCity()
                : Optional.ofNullable(request.getUserRequestContext().getBParam()).map(s -> JsonUtils.fromJson(s, BParam.class)).map(BParam::getJumpCity).orElse(null);
        // 判空拦截
        if (StringUtils.isEmpty(intentionCity)) {
            log.info("intention_city_replace_strategy_get_intention_city_empty, activityCode={}, uid={}", request.getActivityCode(), request.getUserRequestContext().getUid());
            QMonitor.recordOne("intention_city_replace_strategy_get_intention_city_empty", ImmutableMap.of("activityCode", request.getActivityCode()));
            return;
        }
        // 根据意图城市获取对应配置
        RightTwoIntentionCityConfig.RightTwoIntentionCity config = RightTwoIntentionCityConfig.getByCity(intentionCity);
        if (Objects.isNull(config)) {
            log.info("intention_city_replace_strategy_get_config_empty, activityCode={}, intentionCity={}, uid={}", request.getActivityCode(), intentionCity, request.getUserRequestContext().getUid());
            QMonitor.recordOne("intention_city_replace_strategy_get_config_empty", ImmutableMap.of("activityCode", request.getActivityCode()));
            return;
        }
        // 将imageUrl、subTitle、jumpUrl、hideUrl、topTitleUrl塞进Map，往下游传递
        request.getReplaceContentMap().put(ReplaceContentEnum.IMAGE_URL, config.getImageUrl());
        request.getReplaceContentMap().put(ReplaceContentEnum.SUB_TITLE, config.getSubTitle());
        request.getReplaceContentMap().put(ReplaceContentEnum.JUMP_URL, config.getJumpUrl());
        request.getReplaceContentMap().put(ReplaceContentEnum.HIDE_URL, config.getHideUrl());
        request.getReplaceContentMap().put(ReplaceContentEnum.TOP_TITLE_URL, config.getTopTitleUrl());
    }


    @Override
    public String getImageUrl(ReplaceContentRequest request) {
        return request.getReplaceContentMap().get(ReplaceContentEnum.IMAGE_URL);
    }


    @Override
    public String getSubTitle(ReplaceContentRequest request) {
        return request.getReplaceContentMap().get(ReplaceContentEnum.SUB_TITLE);
    }


    @Override
    public String getJumpUrl(ReplaceContentRequest request) {
        return request.getReplaceContentMap().get(ReplaceContentEnum.JUMP_URL);
    }


    @Override
    public String getTopTitleUrl(ReplaceContentRequest request) {
        return request.getReplaceContentMap().get(ReplaceContentEnum.TOP_TITLE_URL);
    }


    @Override
    public String getHideUrl(ReplaceContentRequest request) {
        return request.getReplaceContentMap().get(ReplaceContentEnum.HIDE_URL);
    }


}
