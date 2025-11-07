package com.qunar.marketing.resource.platform.api.service.adapter;

import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceGroupResult;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceResult;
import com.qunar.marketing.resource.platform.position.render.RenderResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 代金券中心资源位结果适配
 *
 * @Author huihui.yan
 * @Date 2025/1/21
 * @Description
 */

@Slf4j
@Service("CouponCenterResultAdapterService")
public class CouponCenterResultAdapterService implements ResultAdapterService {


    @Override
    public RenderResult adapter(UserRequestContext userRequestContext, ResourceGroupResult resourcePositionResult) {
        //判断资源位决策结果是否为空，为空直接返回
        if (resourcePositionResult == null || CollectionUtils.isEmpty(resourcePositionResult.getResources())) {
            return null;
        }
        List<ResourceResult> resources = resourcePositionResult.getResources();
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
