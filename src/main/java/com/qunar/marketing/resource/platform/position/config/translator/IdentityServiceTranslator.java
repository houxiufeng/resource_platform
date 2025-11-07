package com.qunar.marketing.resource.platform.position.config.translator;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.marketing.resource.platform.position.config.IdentityStrategyConfig;
import com.qunar.marketing.resource.platform.position.service.identity.BaseIdentityService;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import qunar.tc.qconfig.client.impl.QConfigTranslator;

import java.util.Optional;

/**
 * 身份判断实现类转换器
 * @author xiaokai.lin
 * @date 2024/11/22 16:25
 */
@Slf4j
public class IdentityServiceTranslator extends QConfigTranslator<BaseIdentityService> {

    @SneakyThrows
    @Override
    public BaseIdentityService translate(String s) {
        try {
            return Optional.ofNullable(s).map(item ->
                    IdentityStrategyConfig.identityServiceMap.get(item.substring(0, 1).toLowerCase() + item.substring(1)))
                    .orElse(null);
        } catch (Exception e) {
            log.error("identity_service_translator_error, config:{}", s, e);
            QMonitor.recordOne("identity_service_translator_error");
            throw e;
        }
    }
}
