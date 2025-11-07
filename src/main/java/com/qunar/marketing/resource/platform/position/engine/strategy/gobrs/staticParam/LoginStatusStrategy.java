package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs.staticParam;

import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class LoginStatusStrategy implements StaticStrategy{
    @Override
    public boolean checkParam(UserRequestContext userRequestContext, String staticKey, String staticVal) {
        return "login".equalsIgnoreCase(staticVal) && StringUtils.isNotBlank(userRequestContext.getUserName())
                || "notLogin".equalsIgnoreCase(staticVal) && StringUtils.isBlank(userRequestContext.getUserName());
    }
}
