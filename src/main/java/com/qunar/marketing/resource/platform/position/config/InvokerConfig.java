package com.qunar.marketing.resource.platform.position.config;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.position.model.InvokerInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QTableConfig;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component("invokerConfig")
@Slf4j
public class InvokerConfig {

    public static Map<String, InvokerInfo> invokerInfoMap;

    @QTableConfig("invoker_config.t")
    private static void parse(List<InvokerInfo> invokerInfos) throws Exception{
        try {
            invokerInfoMap = invokerInfos.stream().collect(Collectors.toMap(InvokerInfo::getInvoker, Function.identity()));;
        } catch (Exception e) {
            log.error("load_invoker_config_error", e);
            QMonitor.recordOne("load_invoker_config_error");
            throw e;
        }
    }

    public static InvokerInfo getInvokerInfoByKey(String key) {
        return CommonUtils.checkNotNull(invokerInfoMap.get(key), String.format("[invokerInfo]%s不存在", key), "invokerInfo_" + key);
    }

}
