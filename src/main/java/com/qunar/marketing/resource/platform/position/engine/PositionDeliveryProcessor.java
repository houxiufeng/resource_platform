package com.qunar.marketing.resource.platform.position.engine;

import com.qunar.market.exception.ServiceException;
import com.qunar.marketing.resource.platform.position.domain.ResourcePositionDomain;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.model.vo.ContentCommonConfigVo;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceGroupResult;

/**
 * 资源位投放请求处理器
 * */
public interface PositionDeliveryProcessor <T extends ContentCommonConfigVo>{

    /**
     * 处理客户端请求
     * */
    ResourceGroupResult<T> processClientDeliveryRequest(UserRequestContext userRequestContext, ResourcePositionDomain resourcePositionDomain) throws ServiceException;

}
