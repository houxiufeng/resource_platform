package com.qunar.marketing.resource.platform.engine.service.action;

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
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.engine.constants.ActionConstant;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.engine.model.ActionResult;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.enums.BusinessTypeEnum;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;

import java.util.List;
import java.util.Map;

import static org.apache.commons.lang3.StringUtils.isAnyBlank;

/**
 * apollo 活动接口
 * https://wiki.corp.qunar.com/pages/viewpage.action?pageId=948874051
 * https://wiki.corp.qunar.com/pages/viewpage.action?pageId=956147470
 */
@Slf4j
@Service("apolloActivityAction")
public class ApolloActivityActionStrategy extends AbstractActionStrategy {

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

    @Override
    public ActionResult doExecute(ActionContext ruleContext) throws Exception {
        // 获取用户信息
        UserRequestContext userRequestContext = ruleContext.getReqContext();
        String userName = userRequestContext.getUserName();
        if (StringUtils.isBlank(userName)) {
            QMonitor.recordOne("apollo_activity_check_un_blank");
            return failResult(FailReasonEnum.USER_NAME_EMPTY);
        }

        // 获取数据库中的配置素材
        PromoteActivityStrategyHistoryDomain promoteActivityStrategyHistoryDomain = ruleContext.getStrategyConfig();
        String contentConfig = promoteActivityStrategyHistoryDomain.getContentConfig();
        JavaType javaType = JsonUtils.buildCollectionType(List.class, JSONObject.class);
        List<JSONObject> jsonList = JsonUtils.fromJson(contentConfig, javaType);
        if (CollectionUtils.isEmpty(jsonList)) {
            log.error("apollo_activity_check_contentConfig_null, userName:{}", userName);
            return failResult(FailReasonEnum.MATERIAL_EMPTY);
        }
        JSONObject jsonContent = jsonList.get(0);
        String fromPage = CommonUtils.getConfigParam(ruleContext, ActionConstant.FROM_PAGE);
        if (StringUtils.isBlank(fromPage)) {
            log.error("apollo_activity_fromPage_null, userName:{}", userName);
            return failResult(FailReasonEnum.PARAM_MISSING);
        }

        PersonalActivityRequestVO personalActivityRequestVO = new PersonalActivityRequestVO();
        CommonVO commonVO = new CommonVO();
        commonVO.setUn(userName);
        commonVO.setFromPage(fromPage);
        personalActivityRequestVO.setCommonVO(commonVO);
        PersonalActivityResultVO personalActivityResultVO = apolloPersonalActivityService.handle(personalActivityRequestVO);
        if (personalActivityResultVO == null || CollectionUtils.isEmpty(personalActivityResultVO.getTriggerResultList())) {
            log.info("apollo_activity_remote_call_isNull, userName:{}", userName);
            QMonitor.recordOne("apollo_activity_remote_call_isNull");
            return failResult(FailReasonEnum.RESULT_EMPTY);
        }
        log.info("apollo_activity_check, userName:{}, personalActivityResultVO:{}", userName, JsonUtils.toJson(personalActivityResultVO));
        Map<String, String> data = personalActivityResultVO.getTriggerResultList().get(0).getData();
        if (data == null || data.isEmpty()) {
            return failResult(FailReasonEnum.RESULT_EMPTY);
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
                    return failResult(FailReasonEnum.INVALID_STATUS);
                }
                if (anyBlank) {
                    log.info("apollo_activity_checkParams_null, userName={}, data={}", userName, JsonUtils.toJson(data));
                    QMonitor.recordOne("apollo_activity_checkParams_null");
                    return failResult(FailReasonEnum.RESULT_FIELDS_MISSING);
                }
                jsonContent.put("subTitle", String.format(jsonContent.getString("subTitle"), data.get("maxReduceAmount"), data.get("moneyFontColor")));
                jsonContent.put("jumpUrl", data.get("buttonJumpUrl"));
                jsonContent.put("btnText", data.get("buttonText"));
            } else if (activitySaveCode.equals(fromPage)) {
                boolean anyBlank = isAnyBlank(data.get("money"), data.get("remainDay"), data.get("businessLine"), data.get("jumpUrl"), data.get("subTitle"));
                if (anyBlank) {
                    log.info("apollo_activity_checkParams_null, userName={}, data={}", userName, JsonUtils.toJson(data));
                    QMonitor.recordOne("apollo_activity_checkParams_null");
                    return failResult(FailReasonEnum.RESULT_FIELDS_MISSING);
                }
                jsonContent.put("hotelFlowOrderBannerMoney", data.get("money"));
                jsonContent.put("hotelFlowOrderBannerDay", data.get("remainDay"));
                jsonContent.put("hotelFlowOrderBannerBusinessName", BusinessTypeEnum.getDesc(data.get("businessLine")));
                jsonContent.put("hotelFlowOrderBannerJumpUrl", data.get("jumpUrl"));
                jsonContent.put("hotelFlowOrderBannerSubtitle", data.get("subTitle"));
            } else {
                return failResult(FailReasonEnum.PARAM_ILLEGAL);
            }
        } catch (Exception e) {
            log.error("apollo_parse_data_error:", e);
            QMonitor.recordOne("apollo_parse_data_error");
            return failResult(FailReasonEnum.EXECUTE_ERROR);
        }
        promoteActivityStrategyHistoryDomain.setContentConfig(JsonUtils.toJson(Lists.newArrayList(jsonObject)));
        return successResult();
    }


}
