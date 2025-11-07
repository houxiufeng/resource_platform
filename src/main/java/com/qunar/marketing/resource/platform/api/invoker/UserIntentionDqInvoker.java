package com.qunar.marketing.resource.platform.api.invoker;

import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.model.Cparam;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.enums.ClientTimeParseEnum;
import com.qunar.marketing.resource.platform.position.model.dto.UserIntentionResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang.StringUtils;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QMapConfig;

import java.util.Date;
import java.util.Map;
import java.util.Objects;

@Slf4j
@Component
@DependsOn("invokerConfig")
public class UserIntentionDqInvoker extends BaseDataQueryInvoker<UserIntentionResponse.UserIntention, Map<String, Object>> {

    @QMapConfig(value = "invoker.properties", key = "user_history_action_type_map", defaultValue = "SEARCH:3")
    public Map<String, Long> userHistoryActionTypeMap;

    private static final String RESOURCE = "resource";
    private static final String GID = "gid";
    public static final String USER_HISTORY_ACTION_TYPE_MAP = "userHistoryActionTypeMap";
    public static final String CPARAM = "cParam";
    public static final String USER_NAME = "userName";

    @Override
    public Map<String, String> buildParamToMap(Map<String, Object> params) throws Exception {
        return null;
    }

    @Override
    public String buildParamToJson(Map<String, Object> params) throws Exception {
        return JsonUtils.toJson(resolveParam(params));
    }

    @Override
    public UserIntentionResponse.UserIntention parseResult(Map<String, Object> params, String response) throws Exception {
        // 解析返回结果
        UserIntentionResponse userIntentionResponse = JsonUtils.fromJson(response, UserIntentionResponse.class);
        if (Objects.isNull(userIntentionResponse) || userIntentionResponse.getCode() != 0 || Objects.isNull(userIntentionResponse.getData())) {
            QMonitor.recordOne("get_user_intention_response_parse_fail");
            return null;
        }
        // 设置缓存
        UserIntentionResponse.UserIntention userIntentionResponseData = userIntentionResponse.getData();
        return userIntentionResponseData;
    }

    @Override
    public String getCacheKey(Map<String, Object> params) {
        Map<String, Object> map = resolveParam(params);
        Map<String, Long> actionTypeMap = (Map<String, Long>)map.get(USER_HISTORY_ACTION_TYPE_MAP);
        return String.format("%s_%s_%s", map.get(GID), map.get(USER_NAME), CommonUtils.mapToSortedString(actionTypeMap));
    }


    public Map<String, Object> resolveParam(Map<String, Object> params) {
        // 参数解析
        Cparam cParam = (Cparam)params.get(CPARAM);
        // 解析客户端时间戳
        Date date = ClientTimeParseEnum.convertDate(cParam.getVid(), cParam.getKe());

        // 构造请求参数
        Map<String, Object> requestParamMap = Maps.newHashMap();
        requestParamMap.put("scene", RESOURCE);
        requestParamMap.put(GID, cParam.getGid());
        requestParamMap.put("vid", cParam.getVid());
        requestParamMap.put("uid", cParam.getUid());
        requestParamMap.put(USER_NAME, params.get(USER_NAME));
        requestParamMap.put("timeStamp", Objects.nonNull(date) ? String.valueOf(date.getTime()) : StringUtils.EMPTY);
        Map<String, Long> userActionTypeMap = (Map<String, Long>)params.get(USER_HISTORY_ACTION_TYPE_MAP);
        requestParamMap.put(USER_HISTORY_ACTION_TYPE_MAP, MapUtils.isEmpty(userActionTypeMap) ? userHistoryActionTypeMap : userActionTypeMap);

        return requestParamMap;
    }

    public UserIntentionResponse.UserIntention getUserIntention(UserRequestContext userRequestContext, Map<String, Long> params) {
        // 参数解析
        Cparam cParam = JsonUtils.fromJson(userRequestContext.getCParam(), Cparam.class);
        if (Objects.isNull(cParam)) {
            log.info("get_user_intention_parse_cParam_error, userRequestContext={}", JsonUtils.toJson(userRequestContext));
            QMonitor.recordOne("get_user_intention_parse_cParam_error");
            return null;
        }

        // 参数校验
        if (org.apache.commons.lang3.StringUtils.isAnyBlank(cParam.getUid(), cParam.getGid(), cParam.getVid())) {
            log.info("get_user_intention_check_param_no_pass, cParam={}", JsonUtils.toJson(cParam));
            QMonitor.recordOne("get_user_intention_check_param_no_pass");
            return null;
        }
        Map<String, Object> map = Maps.newHashMap();
        map.put(USER_HISTORY_ACTION_TYPE_MAP, params);
        map.put(CPARAM, cParam);
        map.put(USER_NAME, userRequestContext.getUserName());
        return query(map);
    }

}
