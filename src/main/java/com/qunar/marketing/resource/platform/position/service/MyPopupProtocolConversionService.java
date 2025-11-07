package com.qunar.marketing.resource.platform.position.service;

import com.alibaba.fastjson.JSONObject;
import com.google.common.collect.Lists;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.exception.ServiceException;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.model.vo.*;
import com.qunar.marketing.resource.platform.position.render.RenderResult;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;
import java.util.*;

@Service
@Slf4j
public class MyPopupProtocolConversionService implements ProtocolConversionService {

    @Resource
    private ClientDeliveryManager clientDeliveryManager;

    @Override
    public Object protocolConversion(UserRequestContext userRequestContext) throws ServiceException {
        ResourceGroupResult resourceGroupResult = clientDeliveryManager.getResourceGroupResult(userRequestContext);
        if (CollectionUtils.isEmpty(resourceGroupResult.getResources())) {
            return null;
        }
        List<ResourceResult> resourceResultList = (List<ResourceResult>)resourceGroupResult.getResources();
        Map<String, Object> result = new HashMap<>();
        for (ResourceResult resourceResult : resourceResultList) {
            if ("myPop".equals(resourceResult.getPosCode())) {
                result.put("popInfo", resourceResult.getSourceMaterial().get(0));
            } else if ("myFloat".equals(resourceResult.getPosCode())) {
                result.put("floatInfo", resourceResult.getSourceMaterial().get(0));
            }
        }
        return result;
    }
}
