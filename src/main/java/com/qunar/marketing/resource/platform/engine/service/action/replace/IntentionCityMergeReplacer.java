package com.qunar.marketing.resource.platform.engine.service.action.replace;

import com.alibaba.fastjson.JSONObject;
import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.UserIntentionDqInvoker;
import com.qunar.marketing.resource.platform.engine.model.ReplaceRequest;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.model.dto.UserIntentionResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * 意图城市合并替换
 */
@Slf4j
@Service("IntentionCityMergeReplacer")
public class IntentionCityMergeReplacer extends AbstractReplacer {

    @Resource
    private UserIntentionDqInvoker userIntentionDqInvoker;

    @Override
    public Map<String, String> doExecute(ReplaceRequest replaceRequest, Map<String, String> fieldResultMap) {
        try {
            // 获取用户意图
            UserIntentionResponse.UserIntention userIntentionInfo = userIntentionDqInvoker.getUserIntention(replaceRequest.getActionContext().getReqContext(), null);
            // 提取意图城市和出发城市
            String intentionCity = null;
            if (userIntentionInfo != null) {
                intentionCity = StringUtils.defaultIfBlank(userIntentionInfo.getIntentionCity(), null);
            }

            PromoteActivityStrategyHistoryDomain strategyConfig = replaceRequest.getActionContext().getStrategyConfig();
            if (StringUtils.isBlank(intentionCity)) {
                log.info("IntentionFromToCityReplace city blank, intentionCity={}, activityCode={}, uid={}, userName={}",
                        intentionCity, strategyConfig.getActivityCode(), replaceRequest.getActionContext().getReqContext().getUid(), replaceRequest.getActionContext().getReqContext().getUserName());
            }
            String contentConfig = strategyConfig.getContentConfig();
            List<JSONObject> contentList = JsonUtils.fromJson(contentConfig, JsonUtils.buildCollectionType(List.class, JSONObject.class));
            JSONObject jsonObject = Optional.ofNullable(contentList).map(x -> x.get(0)).orElse(null);

            //替换之后的值，直接放入resultMap
            fieldResultMap.putAll(fillData(replaceRequest.getFieldList(), jsonObject, intentionCity));
        } catch (Exception e) {
            log.error("IntentionFromToCityReplace error, request:{}", JsonUtils.toJson(replaceRequest), e);
            QMonitor.recordOne("IntentionFromToCityReplace_error");
        }
        return fieldResultMap;
    }

    /**
     *     *专项||福利专项
     *     *标识被替换的占位符，||后面是默认值，如果前面通配符的字段找不到那么用默认值。
     * @param fields
     * @param jsonObject
     * @param intentionCity
     */
    private Map<String, String> fillData(List<String> fields, JSONObject jsonObject, String intentionCity) {
        if (jsonObject == null) {
            return MapUtils.EMPTY_MAP;
        }
        //按照需求，长度不为2的城市不显示，应该显示默认值
        boolean intentionLengthNotTwo = StringUtils.isBlank(intentionCity) || intentionCity.length() != 2;

        Map<String, String> resultMap = Maps.newHashMap();
        for (String field : fields) {
            String originalValue = jsonObject.getString(field);
            if (StringUtils.isBlank(originalValue)) {
                continue;
            }

            String[] split = originalValue.split(Pattern.quote("||"));
            String primaryValue = split[0].trim();
            String defaultValue = (split.length > 1) ? split[1].trim() : primaryValue;
            /**
             * 有通配符*的情况 就是替换意向城市 intentionCity
             */
            resultMap.put(field, intentionLengthNotTwo ? defaultValue : primaryValue.replaceFirst("\\*", intentionCity));
        }
        return resultMap;
    }

}
