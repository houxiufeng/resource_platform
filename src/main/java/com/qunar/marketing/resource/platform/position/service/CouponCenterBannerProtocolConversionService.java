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

/**
 * @author yunhe.wei
 */
@Service
@Slf4j
public class CouponCenterBannerProtocolConversionService implements ProtocolConversionService {

    @Resource
    private ClientDeliveryManager clientDeliveryManager;

    @Override
    public Object protocolConversion(UserRequestContext userRequestContext) throws ServiceException {

        ResourceGroupResult resourceGroupResult = clientDeliveryManager.getResourceGroupResult(userRequestContext);
        if (resourceGroupResult == null || CollectionUtils.isEmpty(resourceGroupResult.getResources())) {
            return null;
        }
        List<ResourceResult> resources = resourceGroupResult.getResources();
        ResourceResult resourceResult = resources.get(0);

        if (CollectionUtils.isEmpty(resourceResult.getSourceMaterial())) {
            return null;
        }


        RenderResult result = new RenderResult();
        result.setResult(resourceResult.getSourceMaterial());
        result.setBackUp(resourceResult.getBackUp());
        return result;
    }


}
