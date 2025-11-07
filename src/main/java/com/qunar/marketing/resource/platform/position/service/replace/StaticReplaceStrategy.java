package com.qunar.marketing.resource.platform.position.service.replace;

import com.qunar.marketing.resource.platform.position.model.dto.ReplaceContentRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

/**
 * 静态替换策略,对上下文中透传过来的远程调用结果替换对应的配置字段。
 * 这个以后可以拓展，现在远程只返回一个值。
 */
@Slf4j
@Service
public class StaticReplaceStrategy extends ReplaceStrategy {

    @Override
    public void execute(ReplaceContentRequest request) {

        String interfaceCallResult = request.getInterfaceCallResult();
        if (StringUtils.isBlank(interfaceCallResult)) {
            return;
        }
        request.getFieldList().forEach(field -> request.getStrategyResultMap().put(field, interfaceCallResult));
    }

}
