package com.qunar.marketing.resource.platform.api.service.adapter;

import com.qunar.marketing.resource.platform.api.model.BaseDataVO;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceGroupResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.stereotype.Service;

/**
 * 通用资源位结果适配封装
 *
 * @Author huihui.yan
 * @Date 2025/1/21
 * @Description
 */

@Slf4j
@Service("CommonResultAdapterService")
public class CommonResultAdapterService implements ResultAdapterService {


    @Override
    public BaseDataVO adapter(UserRequestContext userRequestContext, ResourceGroupResult resourcePositionResult) {
        //判断资源位决策结果是否为空，为空直接返回
        if (resourcePositionResult == null || CollectionUtils.isEmpty(resourcePositionResult.getResources())) {
            return null;
        }
        return resourcePositionResult;
    }


}
