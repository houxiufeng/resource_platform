package com.qunar.marketing.resource.platform.common.invoker;

import com.google.common.collect.Maps;
import com.leeguoo.QOASecurityUtil;
import qunar.tc.qconfig.client.spring.QMapConfig;

import java.util.Map;

/**
 * @author yunhe.wei
 */
public class OaTokenInvoker {

    @QMapConfig(value = "resource.properties", key = "resourceAuditOaToken", defaultValue = "43C18033")
    private static String resourceAuditOaToken;

    public static String getResourceAuditOaToken() {
        return QOASecurityUtil.makeToken("mkt_user_operation", "43C18033");
    }

    public static Map<String, String> getResourceAuditOaHeader() {
        Map<String, String> header = Maps.newHashMap();
        header.put("appcode", "mkt_user_operation");
        header.put("api-token", getResourceAuditOaToken());
        return header;
    }

    public static void main(String[] args) {
       System.out.println(OaTokenInvoker.getResourceAuditOaToken());
    }


}
