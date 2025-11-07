package com.qunar.marketing.resource.platform.position.service;

import com.qunar.market.exception.ServiceException;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;

/**
 *  资源位投放请求处理器
 * */
public interface ProtocolConversionService {


    /**
     * 处理客户端请求
     * */
    Object protocolConversion(UserRequestContext userRequestContext) throws ServiceException;


}
