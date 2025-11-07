package com.qunar.marketing.resource.platform.api.service.adapter;

import com.qunar.marketing.resource.platform.api.model.BaseDataVO;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceGroupResult;

/**
 * @Author huihui.yan
 * @Date 2025/1/20
 * @Description
 */
public interface ResultAdapterService {

    /**
     * 资源位结果适配
     *
     * @param userRequestContext     参数
     * @param resourcePositionResult 资源位统一返回结果
     * @return
     */
    BaseDataVO adapter(UserRequestContext userRequestContext, ResourceGroupResult resourcePositionResult);
}
