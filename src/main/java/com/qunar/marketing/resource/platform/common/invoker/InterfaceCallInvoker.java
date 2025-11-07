package com.qunar.marketing.resource.platform.common.invoker;

import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.http.AsyncHttpUtil;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.model.InterfaceCallResp;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QMapConfig;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 接口调用invoker
 * @author xiaokai.lin
 * @date 2024/3/11 21:3
 */
@Slf4j
@Component
public class InterfaceCallInvoker {

    @QMapConfig(value = "invoker.properties", key = "interface_call_timeout", defaultValue = "500")
    private static long timeout;

    /**
     * 接口调用
     * @param url          接口url
     * @param userName     用户名
     * @param activityMark 活动标识
     * @return             true：校验通过
     */
    public Object call(String url, String userName, String activityMark, UserRequestContext userRequestContext) {
        try {
            // 校验参数
            if (StringUtils.isBlank(userName) || StringUtils.isBlank(activityMark)) {
                return false;
            }
            // 构建参数
            //这里做了一个兼容，如果activityMark就一个值（例如：trainLoserUserReturnCash）那么就直接赋值，如果是一系列参数 例如（bizLine=flight&bizType=&departure=北京&arrival=上海）,那么就拆分参数，然后赋值
            String[] split = activityMark.split("&");
            Map<String, String> extParams = Maps.newHashMap();
            if (split.length == 1) {
                activityMark = split[0];
            } else {
                extParams = Arrays.stream(split).map(x -> x.split("=")).filter(x -> x.length > 1).collect(Collectors.toMap(x -> x[0], x -> x[1]));
                activityMark = null;
            }

            if (StringUtils.isNotBlank(userRequestContext.getDeparture())) {
                extParams.put("departure", userRequestContext.getArrival());
            }

            if (StringUtils.isNotBlank(userRequestContext.getArrival())) {
                extParams.put("arrival", userRequestContext.getArrival());
            }

            Map<String, String> paramMap = Maps.newHashMap();
            paramMap.put("activityMark", activityMark);
            paramMap.put("userName", userName);
            paramMap.putAll(extParams);
            String param = JsonUtils.toJson(paramMap);
            String resp = AsyncHttpUtil.syncPostForJson(url, param, null, "interface_call", timeout);
            // 判断返回
            InterfaceCallResp interfaceCallResp = JsonUtils.fromJson(resp, InterfaceCallResp.class);
            if (interfaceCallResp == null || !(interfaceCallResp.getCode() == HttpStatus.OK.value() || interfaceCallResp.getCode() == 0)) {
                Optional<InterfaceCallResp> res = Optional.ofNullable(interfaceCallResp);
                log.error("interface_call_resp_is_null, url:{}, un:{}, code:{}, msg:{}, data:{}", url, userName,
                        res.map(InterfaceCallResp::getCode).orElse(null), res.map(InterfaceCallResp::getMessage).orElse(null), res.map(InterfaceCallResp::getData).orElse(null));
                QMonitor.recordOne("interface_call_resp_is_null");
                return null;
            }
            log.info("interface_call_success, url:{}, un:{}, data:{}", url, userName, interfaceCallResp.getData());
            return interfaceCallResp.getData();
        } catch (Exception e) {
            log.error("interface_call_error, url:{}, un:{}", url, userName, e);
            QMonitor.recordOne("interface_call_error");
        }
        return null;
    }
}
