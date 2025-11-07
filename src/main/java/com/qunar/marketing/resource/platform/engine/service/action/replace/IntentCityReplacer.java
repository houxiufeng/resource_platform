package com.qunar.marketing.resource.platform.engine.service.action.replace;

import com.google.common.collect.ImmutableMap;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.UserIntentionDqInvoker;
import com.qunar.marketing.resource.platform.common.model.BParam;
import com.qunar.marketing.resource.platform.engine.constants.FieldConstant;
import com.qunar.marketing.resource.platform.engine.model.ReplaceRequest;
import com.qunar.marketing.resource.platform.position.model.dto.UserIntentionResponse;
import com.qunar.marketing.resource.platform.position.model.vo.FourGraphOneTextVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import static com.qunar.marketing.resource.platform.position.config.LeftTwoYaokaCityConfig.replaceCityMap;

/**
 * @Author zichengc.li
 * @Date 2025/1/7 14:02
 * @Description 意图城市 替换
 */
@Slf4j
@Service("IntentCityReplacer")
public class IntentCityReplacer extends AbstractReplacer {

    @Resource
    private UserIntentionDqInvoker userIntentionDqInvoker;


    @Override
    public Map<String, String> doExecute(ReplaceRequest replaceRequest, Map<String, String> fieldResultMap) throws Exception {
        // 获取用户意图
        UserIntentionResponse.UserIntention userIntentionInfo = userIntentionDqInvoker.getUserIntention(replaceRequest.getActionContext().getReqContext(), null);

        // 意图城市为空，则取用户当前定位城市
        String intentionCity = Objects.nonNull(userIntentionInfo) && StringUtils.isNotEmpty(userIntentionInfo.getIntentionCity())
                ? userIntentionInfo.getIntentionCity()
                : Optional.ofNullable(replaceRequest.getActionContext().getReqContext().getBParam()).map(s -> JsonUtils.fromJson(s, BParam.class)).map(BParam::getJumpCity).orElse(null);

        // 判空拦截
        if (StringUtils.isEmpty(intentionCity)) {
            log.info("intention_city_replace_strategy_get_intention_city_empty");
            QMonitor.recordOne("intention_city_replace_strategy_get_intention_city_empty", ImmutableMap.of("activityCode", replaceRequest.getActionContext().getStrategyConfig().getActivityCode()));
            return fieldResultMap;
        }

        // 根据意图城市获取对应配置
        FourGraphOneTextVo cityContent = replaceCityMap.get(intentionCity);
        if (Objects.isNull(cityContent)) {
            log.info("intention_city_replace_strategy_get_config_empty");
            QMonitor.recordOne("intention_city_replace_strategy_get_config_empty", ImmutableMap.of("activityCode", replaceRequest.getActionContext().getStrategyConfig().getActivityCode()));
            return fieldResultMap;
        }

        // 将imageUrl、subTitle、jumpUrl、hideUrl、topTitleUrl塞进Map，往下游传递
        fieldResultMap.put(FieldConstant.IMAGE_URL, cityContent.getImageUrl());
        fieldResultMap.put(FieldConstant.HIDE_URL, cityContent.getHideUrl());
        return fieldResultMap;
    }


}
