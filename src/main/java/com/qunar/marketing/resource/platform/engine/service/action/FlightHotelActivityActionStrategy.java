package com.qunar.marketing.resource.platform.engine.service.action;

import com.alibaba.fastjson.JSONObject;
import com.fasterxml.jackson.databind.JavaType;
import com.google.common.collect.Lists;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.invoker.ActivityTaskDetailDqInvoker;
import com.qunar.marketing.resource.platform.common.enums.ApolloTaskStatusEnum;
import com.qunar.marketing.resource.platform.engine.enums.FailReasonEnum;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.engine.model.ActionResult;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

import static org.apache.commons.lang3.StringUtils.isAnyBlank;

/**
 * 机酒连订服务
 */
@Slf4j
@Service("FlightHotelActivityAction")
public class FlightHotelActivityActionStrategy extends AbstractActionStrategy {

    @Autowired
    private ActivityTaskDetailDqInvoker activityTaskDetailDqInvoker;

    @Override
    public ActionResult doExecute(ActionContext ruleContext) throws Exception {
        // 获取用户信息
        UserRequestContext userRequestContext = ruleContext.getReqContext();
        String userName = userRequestContext.getUserName();
        if (StringUtils.isBlank(userName)) {
            QMonitor.recordOne("FlightHotelActivityActionStrategy_check_un_blank");
            return failResult(FailReasonEnum.USER_NAME_EMPTY);
        }

        // 获取数据库中的配置素材
        PromoteActivityStrategyHistoryDomain promoteActivityStrategyHistoryDomain = ruleContext.getStrategyConfig();
        String contentConfig = promoteActivityStrategyHistoryDomain.getContentConfig();
        JavaType javaType = JsonUtils.buildCollectionType(List.class, JSONObject.class);
        List<JSONObject> jsonList = JsonUtils.fromJson(contentConfig, javaType);
        if (CollectionUtils.isEmpty(jsonList)) {
            log.error("FlightHotelActivityActionStrategy_check_contentConfig_null, userName:{}", userName);
            return failResult(FailReasonEnum.MATERIAL_EMPTY);
        }
        JSONObject jsonContent = jsonList.get(0);

        //调用活动任务相关接口，获取数据
        ActivityTaskDetailDqInvoker.ActivityTaskDetail activityTaskDetail = activityTaskDetailDqInvoker.getActivityTaskDetail(userName);
        if (activityTaskDetail == null) {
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
         */
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("name", jsonContent.getString("taskName"));
        jsonObject.put("special", jsonContent);
        try {
            String iconUrl = activityTaskDetail.getIconUrl();
            String maxReduceAmount = Optional.ofNullable(activityTaskDetail.getExtParams()).map(map -> map.get("maxReduceAmount")).orElse(null);
            String buttonJumpUrl = Optional.ofNullable(activityTaskDetail.getButtonVo()).map(ActivityTaskDetailDqInvoker.ButtonVo::getJumpUrl).orElse(null);
            String buttonText = Optional.ofNullable(activityTaskDetail.getButtonVo()).map(ActivityTaskDetailDqInvoker.ButtonVo::getButtonText).orElse(null);
            boolean anyBlank = isAnyBlank(iconUrl, maxReduceAmount, buttonJumpUrl, buttonText);
            jsonContent.put("titleIcon", iconUrl);
            /**
             * 根据任务状态取不同的日期和剩余时间
             * taskStaus=PROCESSING→completeRemainDays(剩余天数)、completeValidYear（截止年）completeValidMonth（截止月）、completeValidDay（截止日）
             * taskStaus=COMPLETED→waitDrawRemainDays(剩余天数)、waitDrawValidYear（截止年）、waitDrawValidMonth（截止月）、waitDrawValidDay（截止日）
             */
            if (ApolloTaskStatusEnum.PROCESSING.getCode().equals(activityTaskDetail.getTaskStatus())) {
                String completeValidMonth = Optional.ofNullable(activityTaskDetail.getExtParams()).map(map -> map.get("completeValidMonth")).orElse(null);
                String completeValidDay = Optional.ofNullable(activityTaskDetail.getExtParams()).map(map -> map.get("completeValidDay")).orElse(null);
                anyBlank = anyBlank || isAnyBlank(completeValidMonth, completeValidDay);
                jsonContent.put("dateInfo", String.format(jsonContent.getString("dateInfo"), completeValidMonth, completeValidDay));
            } else if (ApolloTaskStatusEnum.COMPLETED.getCode().equals(activityTaskDetail.getTaskStatus())) {
                String waitDrawValidMonth = Optional.ofNullable(activityTaskDetail.getExtParams()).map(map -> map.get("waitDrawValidMonth")).orElse(null);
                String waitDrawValidDay = Optional.ofNullable(activityTaskDetail.getExtParams()).map(map -> map.get("waitDrawValidDay")).orElse(null);
                anyBlank = anyBlank || isAnyBlank(waitDrawValidMonth, waitDrawValidDay);
                jsonContent.put("dateInfo", String.format(jsonContent.getString("dateInfo"), waitDrawValidMonth, waitDrawValidDay));
            } else {
                return failResult(FailReasonEnum.PARAM_ILLEGAL);
            }
            if (anyBlank) {
                log.info("FlightHotelActivityActionStrategy_checkParams_null, userName={}, data={}", userName, JsonUtils.toJson(activityTaskDetail));
                QMonitor.recordOne("FlightHotelActivityActionStrategy_checkParams_null");
                return failResult(FailReasonEnum.RESULT_FIELDS_MISSING);
            }
            jsonContent.put("subTitle", String.format(jsonContent.getString("subTitle"), maxReduceAmount, StringUtils.defaultIfBlank(jsonContent.getString("moneyFontColor"), "#ff0000")));
            jsonContent.put("jumpUrl", buttonJumpUrl);
            jsonContent.put("btnText", buttonText);
        } catch (Exception e) {
            log.error("FlightHotelActivityActionStrategy_parse_data_error:", e);
            QMonitor.recordOne("FlightHotelActivityActionStrategy_parse_data_error");
            return failResult(FailReasonEnum.EXECUTE_ERROR);
        }
        promoteActivityStrategyHistoryDomain.setContentConfig(JsonUtils.toJson(Lists.newArrayList(jsonObject)));
        return successResult();
    }

}
