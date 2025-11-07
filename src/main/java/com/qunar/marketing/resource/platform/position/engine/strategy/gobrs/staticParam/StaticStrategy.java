package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs.staticParam;

import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;

public interface StaticStrategy {
    boolean checkParam(UserRequestContext userRequestContext, String staticKey, String staticVal);
}
