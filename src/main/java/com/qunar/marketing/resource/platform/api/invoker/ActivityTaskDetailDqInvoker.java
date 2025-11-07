package com.qunar.marketing.resource.platform.api.invoker;

import com.google.common.collect.Maps;
import com.qunar.market.util.JsonUtils;
import lombok.Builder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.USER_NAME;

/**
 * 活动任务相关接口
 * https://wiki.corp.qunar.com/pages/viewpage.action?pageId=948864341
 */
@Slf4j
@Service
@DependsOn("invokerConfig")
public class ActivityTaskDetailDqInvoker extends BaseDataQueryInvoker<ActivityTaskDetailDqInvoker.SupercellTaskCenterResponse, Map<String, String>> {

    @QMapConfig(value = "invoker.properties", key = "packageCode", defaultValue = "inter_flight_hotel_booking_task")
    private static String packageCode;

    @QMapConfig(value = "invoker.properties", key = "activityCode", defaultValue = "inter_flight_hotel_booking_task")
    private static String activityCode;

    @QMapConfig(value = "invoker.properties", key = "businessSource", defaultValue = "inter_flight_hotel")
    public static String businessSource;

    @Override
    public Map<String, String> buildParamToMap(Map<String, String> params) throws Exception {
        return params;
    }

    @Override
    public String buildParamToJson(Map<String, String> params) throws Exception {
        return null;
    }

    @Override
    public SupercellTaskCenterResponse parseResult(Map<String, String> params, String response) throws Exception {
        SupercellTaskCenterResponse activityTaskResponse = JsonUtils.fromJson(response, SupercellTaskCenterResponse.class);
        if (activityTaskResponse == null || activityTaskResponse.getStatus() != 0 || CollectionUtils.isEmpty(activityTaskResponse.getTaskItemVoList())) {
            return null;
        }
        log.info("activityTaskResponse={}, params={}", JsonUtils.toJson(activityTaskResponse), JsonUtils.toJson(params));
        return activityTaskResponse;
    }

    @Override
    public String getCacheKey(Map<String, String> params) {
        return String.format("%s_%s", params.get(activityCode), params.get(USER_NAME));
    }

    public ActivityTaskDetailDqInvoker.ActivityTaskDetail getActivityTaskDetail(String userName) {
        if (StringUtils.isBlank(userName)) {
            return null;
        }
        HashMap<String, String> params = Maps.newHashMap();
        params.put("packageCode", packageCode);
        params.put("activityCode", activityCode);
        params.put("businessSource", businessSource);
        params.put(USER_NAME, userName);
        return Optional.ofNullable(query(params)).map(SupercellTaskCenterResponse::getTaskItemVoList).map(x -> x.get(0)).orElse(null);
    }


    @Data
    public static class SupercellTaskCenterResponse {
        private Integer status;

        private String message;

        private List<ActivityTaskDetail> taskItemVoList;
    }

    @Data
    public static class ActivityTaskDetail {
        /**
         * 图标
         */
        private String iconUrl;
        /**
         * taskStatus, PROCESSING-已激活，COMPLETED-已完成
         */
        private String taskStatus;
        /**
         * 业务线：国际机票
         */
        private String businessLine;
        /**
         * 点击跳转的地址
         */
        private String jumpUrl;
        /**
         * 副标题
         */
        private String subTitle;
        private ButtonVo buttonVo;
        //completeValidMonth, completeValidDay, waitDrawValidMonth, waitDrawValidDay
        private Map<String, String> extParams;
    }

    @Data
    public static class ButtonVo {
        private String buttonText;
        private String jumpUrl;
    }
}
