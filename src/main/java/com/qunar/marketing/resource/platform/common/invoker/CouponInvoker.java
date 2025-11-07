package com.qunar.marketing.resource.platform.common.invoker;

import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.http.AsyncHttpUtil;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.enums.IdentityEnum;
import com.qunar.marketing.resource.platform.common.model.CouponData;
import com.qunar.marketing.resource.platform.common.model.ThorCouponData;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QMapConfig;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * 膨胀券接口
 *
 * @author xiaokai.lin
 * @date 2023/11/14 18:53
 */
@Slf4j
@Component
public class CouponInvoker {

    /**
     * 发券接口url
     */
    @QMapConfig(value = "invoker.properties", key = "queryAndGrantCouponNewUserUrl", defaultValue = "http://thor.corp.qunar.com/inner/newUser/acquireAndDefault/grant/")
    private String queryAndGrantCouponNewUserUrl;

    /**
     * 发券接口url
     */
    @QMapConfig(value = "invoker.properties", key = "queryAndGrantCouponOldUserUrl", defaultValue = "http://thor.corp.qunar.com/inner/oldUser/loseRiskUser/grantAndQuery/")
    private String queryAndGrantCouponOldUserUrl;

    /**
     * 发券接口超时
     */
    @QMapConfig(value = "invoker.properties", key = "grantCouponBySourceTimeout", defaultValue = "1000")
    private static long grantCouponBySourceTimeout;

    /**
     * 新发券接口url
     */
    @QMapConfig(value = "invoker.properties", key = "queryAndGrantNewUrl", defaultValue = "http://useroperation.corp.qunar.com/strategy/activityCoupon/grantOrQueryLast/byCouponSceneCode")
    private static String queryAndGrantNewUrl;

    /**
     * 新发券接口开关
     */
    @QMapConfig(value = "invoker.properties", key = "newCouponSwitch", defaultValue = "false")
    private static boolean newCouponSwitch;

    /**
     * 新发券接口超时
     */
    @QMapConfig(value = "invoker.properties", key = "newGrantCouponTimeout", defaultValue = "1000")
    private static long newGrantCouponTimeout;


    private String httpRequest(String userName, String source, String businessLine, String origin, List<String> identityEnum) {
        Map<String, String> paramMap = Maps.newHashMap();
        paramMap.put("userName", userName);
        paramMap.put("businessLine", businessLine);
        paramMap.put("origin", origin);
        if (newCouponSwitch) {
            paramMap.put("couponSceneCode", source);
            if (CollectionUtils.isEmpty(identityEnum)) {
                identityEnum = List.of("UN_KNOWN");
            }
            paramMap.put("identityEnumList", String.join(",", identityEnum));
            QMonitor.recordOne("new_coupon_invoker_process");
            return AsyncHttpUtil.syncPostForForm(queryAndGrantNewUrl , paramMap, null, "new_query_and_grant_coupon", newGrantCouponTimeout);
        }
        return AsyncHttpUtil.syncPostForForm(getCouponUrl(identityEnum) + source, paramMap, null, "query_and_grant_coupon", grantCouponBySourceTimeout);
    }


    /**
     * 发券
     *
     * @param userName 用户名
     * @param source   膨胀来源
     */
    public CouponData grantCouponBySource(String userName, String source, String businessLine, String origin, List<String> identityEnum) {
        try {
            String resp = httpRequest(userName, source, businessLine, origin, identityEnum);
            if (StringUtils.isBlank(resp)) {
                return null;
            }
            CouponResponse couponResponse = JsonUtils.fromJson(resp, CouponResponse.class);
            if (couponResponse == null || couponResponse.getStatus() != 0) {
                return null;
            }
            return couponResponse.getData();
        } catch (Exception e) {
            QMonitor.recordOne("query_and_grant_coupon_err");
            log.error("query_and_grant_coupon_err source:{},userName:{},businessLine:{},origin:{}", source, userName, businessLine, origin, e);
        }
        return null;
    }


    public ThorCouponData grantCouponBySourceV2(String userName, String source, String businessLine, String origin, List<String> identityEnum) {
        try {
            String resp = httpRequest(userName, source, businessLine, origin, identityEnum);
            if (StringUtils.isBlank(resp)) {
                return null;
            }
            ThorCouponResponse couponResponse = JsonUtils.fromJson(resp, ThorCouponResponse.class);
            if (couponResponse == null || couponResponse.getStatus() != 0) {
                return null;
            }
            return couponResponse.getData();
        } catch (Exception e) {
            QMonitor.recordOne("query_and_grant_coupon_err_v2");
            log.error("query_and_grant_coupon_err_v2 source:{},userName:{},businessLine:{},origin:{}", source, userName, businessLine, origin, e);
        }
        return null;
    }


    String getCouponUrl(List<String> identityEnum) {
        if (CollectionUtils.isEmpty(identityEnum)) {
            return queryAndGrantCouponNewUserUrl;
        }
        if (identityEnum.contains(IdentityEnum.LOSER_RISK_USER.name()) || identityEnum.contains(IdentityEnum.LOSER_USER.name())) {
            return queryAndGrantCouponOldUserUrl;
        }
        return queryAndGrantCouponNewUserUrl;
    }

    @Data
    public static class CouponResponse {
        private int status;
        private String message;
        private CouponData data;
    }

    @Data
    public static class ThorCouponResponse {
        private int status;
        private String message;
        private ThorCouponData data;
    }

}
