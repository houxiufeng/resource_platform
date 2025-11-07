package com.qunar.marketing.resource.platform.position.service;

import com.qunar.market.exception.ServiceException;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceGroupResult;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceResult;
import com.qunar.marketing.resource.platform.position.render.RenderResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

@Service
@Slf4j
public class CommonProtocolConversionService implements ProtocolConversionService {

    @Resource
    private ClientDeliveryManager clientDeliveryManager;

    @Override
    public Object protocolConversion(UserRequestContext userRequestContext) throws ServiceException {

        return clientDeliveryManager.getResourceGroupResult(userRequestContext);
    }


}
