package com.qunar.marketing.resource.platform.common.invoker;

import com.google.common.collect.Maps;
import com.qunar.flight.mobile.api.activity.ApolloPersonalActivityService;
import com.qunar.flight.mobile.vo.CommonVO;
import com.qunar.flight.mobile.vo.activity.PersonalActivityRequestVO;
import com.qunar.flight.mobile.vo.activity.PersonalActivityResultVO;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.http.AsyncHttpUtil;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.config.RemoteInvokerPropertyConfig;
import com.qunar.marketing.resource.platform.common.model.ApiResponse;
import com.qunar.marketing.resource.platform.common.model.Cparam;
import com.qunar.pay.external.QunarPayHelper;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.dubbo.config.annotation.DubboReference;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Component;
import qunar.ucenter.homefront.hotelflow.api.*;

import java.util.Map;
import java.util.Optional;


/**
 *
 */
@Slf4j
@Component
public class RemoteInvoker {

    @DubboReference(version = "1.0.0", registry = "voucher", id = "apolloPersonalActivityService", check = false, timeout = 500, cluster = "failfast")
    private ApolloPersonalActivityService apolloPersonalActivityService;

    @DubboReference(version = "1.0.0", registry = "hotelPopup", id = "hotelFlowService", check = false, timeout = 500, cluster = "failfast")
    private HotelFlowService hotelFlowService;


    public Map<String, String> getActivityInfo(String userName, String activityCode, String fromPage, Cparam cparam) {
        if (StringUtils.isBlank(userName)) {
            return null;
        }
        long start = System.currentTimeMillis();
        try {
            PersonalActivityRequestVO personalActivityRequestVO = new PersonalActivityRequestVO();
            CommonVO commonVO = new CommonVO();
            BeanUtils.copyProperties(cparam, commonVO);
            commonVO.setUn(userName);
            commonVO.setFromPage(fromPage);
            personalActivityRequestVO.setCommonVO(commonVO);
            Map<String, String> extMap = Maps.newHashMap();
            extMap.put("activityCode", activityCode);
            personalActivityRequestVO.setExtMap(extMap);
            PersonalActivityResultVO personalActivityResultVO = apolloPersonalActivityService.handle(personalActivityRequestVO);
            if (personalActivityResultVO == null || CollectionUtils.isEmpty(personalActivityResultVO.getTriggerResultList())) {
                log.info("apollo_activity_response_isNull, userName:{}, activityCode:{}", userName, activityCode);
                QMonitor.recordOne("RemoteInvoker_getActivityInfo_error");
                return null;
            }
            log.info("RemoteInvoker.getActivityInfo, userName:{}, activityCode:{}, personalActivityResultVO:{}", userName, activityCode, JsonUtils.toJson(personalActivityResultVO));
            return personalActivityResultVO.getTriggerResultList().stream().filter(x -> x.getActivityCode().equals(activityCode)).findFirst().map(x -> x.getData()).orElse(null);
        } catch (Exception e) {
            log.error("RemoteInvoker.getActivityInfo error, user:{}, activityCode:{}, fromPage:{}", userName, activityCode, fromPage, e);
            QMonitor.recordOne("RemoteInvoker_getActivityInfo_exception");
        } finally {
            QMonitor.recordQuantile("RemoteInvoker_getActivityInfo_latency", System.currentTimeMillis() - start);
        }
        return null;
    }

    public BenefitPopup getBenefitPopupData(String uuid, String scene, CommonParam commonParam) {
        long start = System.currentTimeMillis();
        HotelFlowParam hotelFlowParam = new HotelFlowParam();
        try {
            hotelFlowParam.setUuid(uuid);
            hotelFlowParam.setCommonParam(commonParam);
            hotelFlowParam.setScene(scene);
            hotelFlowParam.setPopupVersion(RemoteInvokerPropertyConfig.POPUP_VERSION);
            ResultVO<BenefitPopup> benefitPopupResultVO = hotelFlowService.benefitPopup(hotelFlowParam);
            if (benefitPopupResultVO == null || benefitPopupResultVO.getData() == null) {
                log.info("hotelFlowService.benefitPopup_fail, param={}", JsonUtils.toJson(hotelFlowParam));
                return null;
            }
            log.info("getBenefitPopupData, param={}, result={}", JsonUtils.toJson(hotelFlowParam), JsonUtils.toJson(benefitPopupResultVO));
            return benefitPopupResultVO.getData();
        } catch (Exception e) {
            log.error("getBenefitPopupData error, uuid:{}, hotelFlowParam:{}", uuid, JsonUtils.toJson(hotelFlowParam), e);
            QMonitor.recordOne("getBenefitPopupData_exception");
        } finally {
            QMonitor.recordQuantile("getBenefitPopupData_latency", System.currentTimeMillis() - start);
        }
        return null;
    };

    public BenefitPopup getBenefitPopupDataV2(String uuid, String scene, CommonParam commonParam) {
        long start = System.currentTimeMillis();
        HotelFlowParam hotelFlowParam = new HotelFlowParam();
        try {
            hotelFlowParam.setUuid(uuid);
            hotelFlowParam.setCommonParam(commonParam);
            hotelFlowParam.setScene(scene);
            hotelFlowParam.setPopupVersion(RemoteInvokerPropertyConfig.POPUP_VERSION);
            ResultVO<BenefitPopup> benefitPopupResultVO = hotelFlowService.benefitPopupV2(hotelFlowParam);
            if (benefitPopupResultVO == null || benefitPopupResultVO.getData() == null) {
                log.info("hotelFlowService.benefitPopupV2_fail, param={}", JsonUtils.toJson(hotelFlowParam));
                return null;
            }
            return benefitPopupResultVO.getData();
        } catch (Exception e) {
            log.error("getBenefitPopupDataV2 error, uuid:{}, hotelFlowParam:{}", uuid, JsonUtils.toJson(hotelFlowParam), e);
            QMonitor.recordOne("getBenefitPopupDataV2_exception");
        } finally {
            QMonitor.recordQuantile("getBenefitPopupDataV2_latency", System.currentTimeMillis() - start);
        }
        return null;

    };

    public boolean freqRecordpop(String uid, String page, String pop) {
        Map<String, String> param = Maps.newHashMap();
        try {
            param.put("username", uid);
            param.put("page", page);
            param.put("pop", pop);
            String paramJson = JsonUtils.toJson(param);
            String result = AsyncHttpUtil.syncPostForJson(RemoteInvokerPropertyConfig.getFreqRecordpopUrl(), paramJson, null, "freqRecordpop", RemoteInvokerPropertyConfig.getFreqRecordPopTimeout());
            ApiResponse freqRecordpopResponse = JsonUtils.fromJson(result, ApiResponse.class);
            if (freqRecordpopResponse == null || freqRecordpopResponse.getCode() != 0) {
                log.error("freqRecordpop_failed, param:{}, resp:{}", param, Optional.ofNullable(freqRecordpopResponse).map(x -> JsonUtils.toJson(x)).orElse(""));
                QMonitor.recordOne("freqRecordpop_failed");
                return false;
            }
            log.info("freqRecordpop_success, param:{}", param);
            return true;
        } catch (Exception e) {
            log.error("freqRecordpop_exception, param:{}", JsonUtils.toJson(param), e);
            QMonitor.recordOne("freqRecordpop_exception");
        }
        return false;
    }

    private String createHmac(Map<String, String> params) {
        return QunarPayHelper.sign(params, RemoteInvokerPropertyConfig.getFinancialAresSignKey(), "MD5");
    }
}


