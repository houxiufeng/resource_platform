package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs.staticParam;

import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.enums.AppletBizEnum;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.Arrays;

@Slf4j
@Service
public class BizLineStrategy implements StaticStrategy{
    @Override
    public boolean checkParam(UserRequestContext userRequestContext, String staticKey, String staticVal) {
        //如果配置的是全部，那么只要biz是枚举的一种就认为是符合条件。
        if ("ALL".equalsIgnoreCase(staticVal)) {
            return Arrays.stream(AppletBizEnum.values()).map(AppletBizEnum::getCode).anyMatch(x -> x.equalsIgnoreCase(userRequestContext.getBiz()));
        }
        return StringUtils.containsIgnoreCase(staticVal, StringUtils.defaultIfEmpty(userRequestContext.getBiz(), null));
    }
}
