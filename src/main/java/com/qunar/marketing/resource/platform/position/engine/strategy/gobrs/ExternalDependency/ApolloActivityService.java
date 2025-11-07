package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs.ExternalDependency;

import com.alibaba.fastjson.JSONObject;
import com.fasterxml.jackson.databind.JavaType;
import com.google.common.collect.Lists;
import com.qunar.flight.mobile.api.activity.ApolloPersonalActivityService;
import com.qunar.flight.mobile.vo.CommonVO;
import com.qunar.flight.mobile.vo.activity.PersonalActivityRequestVO;
import com.qunar.flight.mobile.vo.activity.PersonalActivityResultVO;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.enums.ApolloTaskStatusEnum;
import com.qunar.marketing.resource.platform.common.util.JsonDiffUtils;
import com.qunar.marketing.resource.platform.position.config.RemoteServiceConfig;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.engine.strategy.gobrs.CreditGrantStrategy;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.enums.BusinessTypeEnum;
import com.qunar.marketing.resource.platform.position.model.RemoteServiceInfo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

import static org.apache.commons.lang3.StringUtils.isAnyBlank;

/**
 * apollo 活动接口
 * https://wiki.corp.qunar.com/pages/viewpage.action?pageId=948874051
 * https://wiki.corp.qunar.com/pages/viewpage.action?pageId=956147470
 */
@Slf4j
@Service
@Deprecated
public class ApolloActivityService implements ExternalDependencyService {

    /**
     * 机酒连定
     */
    @QMapConfig(value = "invoker.properties", key = "activity_jjld_code", defaultValue = "common_order_list_banner_gjjj")
    private static String activityJJLDCode;
    /**
     * 省钱任务
     */
    @QMapConfig(value = "invoker.properties", key = "activity_save_code", defaultValue = "common_order_list_banner")
    private static String activitySaveCode;

    @DubboReference(version = "1.0.0", registry = "voucher", id = "apolloPersonalActivityService", check = false, timeout = 500, cluster = "failfast")
    private ApolloPersonalActivityService apolloPersonalActivityService;

    @QMapConfig(value = "resource.properties", key = "businessLines", defaultValue = "train")
    private static List<String> businessLines;

    @QMapConfig(value = "resource.properties", key = "performanceNoteBusinessTypes", defaultValue = "hotel")
    private static List<String> performanceNoteBusinessTypes;

    @QMapConfig(value = "resource.properties", key = "performanceNoteBusinessTypes", defaultValue = "100")
    private static List<String> performanceNoteExecutionStatuses;

    //机酒连定diff开关
    @QMapConfig(value = "resource.properties", key = "gjjj_switch", defaultValue = "false")
    private static boolean gjjjSwitch;

    @Resource(name = "positionDiffExecutor")
    private ExecutorService positionDiffExecutor;

    @Autowired
    private FlightHotelActivityService flightHotelActivityService;
    @Autowired
    private CreditGrantStrategy creditGrantStrategy;

    @Override
    public Boolean isCheck(PositionStrategyContext strategyContext) {
        // 获取用户信息
        UserRequestContext userRequestContext = strategyContext.getUserRequestContext();
        String userName = userRequestContext.getUserName();
        if (StringUtils.isBlank(userName)) {
            QMonitor.recordOne("apollo_activity_check_un_blank");
            return false;
        }

        // 获取数据库中的配置素材
        PromoteActivityStrategyHistoryDomain promoteActivityStrategyHistoryDomain = strategyContext.getConfigInfo().getPromoteActivityStrategyHistoryDomain();
        String contentConfig = promoteActivityStrategyHistoryDomain.getContentConfig();
        JavaType javaType = JsonUtils.buildCollectionType(List.class, JSONObject.class);
        List<JSONObject> jsonList = JsonUtils.fromJson(contentConfig, javaType);
        if (CollectionUtils.isEmpty(jsonList)) {
            log.error("apollo_activity_check_contentConfig_null, userName:{}", userName);
            return false;
        }
        JSONObject jsonContent = jsonList.get(0);
        //获取qconfig中dubbo ApolloActivityService#handle的配置参数，因为不通的活动fromPage参数不一样。
        RemoteServiceInfo remoteServiceInfo = RemoteServiceConfig.findRemoteServiceInfo(strategyContext.getConfigInfo().getPromoteActivityHistoryDomain().getResourceCode(),
                promoteActivityStrategyHistoryDomain.getActivityCode(), this.getClass().getSimpleName());
        if (remoteServiceInfo == null) {
            log.error("apollo_activity_check_remoteServiceInfo_null, userName:{}", userName);
            return false;
        }

        PersonalActivityRequestVO personalActivityRequestVO = new PersonalActivityRequestVO();
        CommonVO commonVO = new CommonVO();
        commonVO.setUn(userName);
        String fromPage = Optional.ofNullable(remoteServiceInfo.getParams()).map(x -> x.getString("fromPage")).orElse("");
        commonVO.setFromPage(fromPage);
        personalActivityRequestVO.setCommonVO(commonVO);
        PersonalActivityResultVO personalActivityResultVO = apolloPersonalActivityService.handle(personalActivityRequestVO);
        if (personalActivityResultVO == null || CollectionUtils.isEmpty(personalActivityResultVO.getTriggerResultList())) {
            log.info("apollo_activity_remote_call_isNull, userName:{}", userName);
            QMonitor.recordOne("apollo_activity_remote_call_isNull");
            return false;
        }
        log.info("apollo_activity_check, userName:{}, personalActivityResultVO:{}", userName, JsonUtils.toJson(personalActivityResultVO));
        Map<String, String> data = personalActivityResultVO.getTriggerResultList().get(0).getData();
        if (data == null || data.isEmpty()) {
            return false;
        }
        //拼接参数，直接返回给前端需要的格式，下面都是数据组装
        //如果数据有缺失，那么就返回null。
        /**
         * leftBackImg  we
         * rightBackImg we
         * icon we
         * taskName we
         * titleIcon -> iconUrl
         * dateInfo -> %s月%s日前可享 ------(PROCESSING)completeValidMonth/completeValidDay  or (COMPLETED)waitDrawValidMonth/waitDrawValidDay
         * subTitle -> 境外酒店，可退{￥%s,%s}机票税费  ------maxReduceAmount/moneyFontColor
         * jumpUrl -> buttonJumpUrl
         * btnText -> buttonText
         * *******************************
         * taskName we
         * hotelFlowOrderBannerImageUrl we
         * hotelFlowOrderBannerMoney -> money
         * hotelFlowOrderBannerDay -> remainDay
         * hotelFlowOrderBannerBusinessName -> businessLine
         * hotelFlowOrderBannerIconUrl we
         * hotelFlowOrderBannerJumpUrl -> jumpUrl
         * hotelFlowOrderBannerSubtitle -> subTitle
         *
         */
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("name", jsonContent.getString("taskName"));
        jsonObject.put("special", jsonContent);
        try {
            if (activityJJLDCode.equals(fromPage)) {
                boolean anyBlank = isAnyBlank(data.get("iconUrl"), data.get("maxReduceAmount"), data.get("moneyFontColor"), data.get("buttonJumpUrl"), data.get("buttonText"));
                jsonContent.put("titleIcon", data.get("iconUrl"));
                /**
                 * 根据任务状态取不同的日期和剩余时间
                 * taskStaus=PROCESSING→completeRemainDays(剩余天数)、completeValidYear（截止年）completeValidMonth（截止月）、completeValidDay（截止日）
                 * taskStaus=COMPLETED→waitDrawRemainDays(剩余天数)、waitDrawValidYear（截止年）、waitDrawValidMonth（截止月）、waitDrawValidDay（截止日）
                 */
                if (ApolloTaskStatusEnum.PROCESSING.getCode().equals(data.get("taskStatus"))) {
                    anyBlank = anyBlank || isAnyBlank(data.get("completeValidMonth"), data.get("completeValidDay"));
                    jsonContent.put("dateInfo", String.format(jsonContent.getString("dateInfo"), data.get("completeValidMonth"), data.get("completeValidDay")));
                } else if (ApolloTaskStatusEnum.COMPLETED.getCode().equals(data.get("taskStatus"))) {
                    anyBlank = anyBlank || isAnyBlank(data.get("waitDrawValidMonth"), data.get("waitDrawValidDay"));
                    jsonContent.put("dateInfo", String.format(jsonContent.getString("dateInfo"), data.get("waitDrawValidMonth"), data.get("waitDrawValidDay")));
                } else {
                    return false;
                }
                if (anyBlank) {
                    log.info("apollo_activity_checkParams_null, userName={}, data={}", userName, JsonUtils.toJson(data));
                    QMonitor.recordOne("apollo_activity_checkParams_null");
                    return false;
                }
                jsonContent.put("subTitle", String.format(jsonContent.getString("subTitle"), data.get("maxReduceAmount"), data.get("moneyFontColor")));
                jsonContent.put("jumpUrl", data.get("buttonJumpUrl"));
                jsonContent.put("btnText", data.get("buttonText"));
                if (gjjjSwitch) {
                    CompletableFuture.runAsync(() -> {
                        try {
                            JSONObject content = flightHotelActivityService.getContent(contentConfig, userName);
                            Pair<Boolean, String> diff = JsonDiffUtils.diff(jsonObject, content);
                            if (!diff.getLeft()) {
                                QMonitor.recordOne("common_order_list_banner_gjjj_result_not_match");
                                log.info("common_order_list_banner_gjjj_result_not_match, userName={}, jsonObject={}, content={}, diff={}", userName, jsonObject, content, diff.getRight());
                            }
                        } catch (Exception e) {
                            QMonitor.recordOne("common_order_list_banner_gjjj_result_diff_error");
                            log.error("common_order_list_banner_gjjj_result_diff_error", e);
                        } finally {
                            QMonitor.recordOne("common_order_list_banner_gjjj_result");
                        }
                    });
                }
            } else if (activitySaveCode.equals(fromPage)) {
                boolean anyBlank = isAnyBlank(data.get("money"), data.get("remainDay"), data.get("businessLine"), data.get("jumpUrl"), data.get("subTitle"));
                if (anyBlank) {
                    log.info("apollo_activity_checkParams_null, userName={}, data={}", userName, JsonUtils.toJson(data));
                    QMonitor.recordOne("apollo_activity_checkParams_null");
                    return false;
                }
                jsonContent.put("hotelFlowOrderBannerMoney", data.get("money"));
                jsonContent.put("hotelFlowOrderBannerDay", data.get("remainDay"));
                jsonContent.put("hotelFlowOrderBannerBusinessName", BusinessTypeEnum.getDesc(data.get("businessLine")));
                jsonContent.put("hotelFlowOrderBannerJumpUrl", data.get("jumpUrl"));
                jsonContent.put("hotelFlowOrderBannerSubtitle", data.get("subTitle"));
                if (gjjjSwitch) {
                    CompletableFuture.runAsync(() -> {
                        try {
                            JSONObject content = creditGrantStrategy.getContent(strategyContext, contentConfig, businessLines, fromPage, performanceNoteBusinessTypes, performanceNoteExecutionStatuses);
                            //这里有两个无用的字段，位了不影响diff逻辑，干掉再diff
                            JSONObject clone = jsonObject.clone();
                            clone.remove("jumpUrl");
                            clone.remove("titleIcon");
                            Pair<Boolean, String> diff = JsonDiffUtils.diff(clone, content);
                            if (!diff.getLeft()) {
                                QMonitor.recordOne("common_order_list_banner_result_not_match");
                                log.info("common_order_list_banner_result_not_match, userName={}, jsonObject={}, content={}, diff={}", userName, clone, content, diff.getRight());
                            }
                        } catch (Exception e) {
                            QMonitor.recordOne("common_order_list_banner_result_diff_error");
                            log.error("common_order_list_banner_result_diff_error", e);
                        } finally {
                            QMonitor.recordOne("common_order_list_banner_result");
                        }
                    }, positionDiffExecutor);
                }
            } else {
                return false;
            }
        } catch (Exception e) {
            log.error("apollo_parse_data_error:", e);
            QMonitor.recordOne("apollo_parse_data_error");
            return false;
        }

        strategyContext.getConfigInfo().getPromoteActivityStrategyHistoryDomain().setContentConfig(JsonUtils.toJson(Lists.newArrayList(jsonObject)));
        return true;
    }

}
