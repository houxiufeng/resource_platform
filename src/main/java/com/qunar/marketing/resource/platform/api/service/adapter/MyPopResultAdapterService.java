package com.qunar.marketing.resource.platform.api.service.adapter;

import com.qunar.marketing.resource.platform.api.model.MyPopupInfoData;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceGroupResult;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 我的页面弹窗结果适配
 *
 * @Author huihui.yan
 * @Date 2025/1/21
 * @Description
 */

@Slf4j
@Service("MyPopResultAdapterService")
public class MyPopResultAdapterService implements ResultAdapterService {


    @Override
    public MyPopupInfoData adapter(UserRequestContext userRequestContext, ResourceGroupResult resourcePositionResult) {
        if (resourcePositionResult == null || CollectionUtils.isEmpty(resourcePositionResult.getResources())) {
            return null;
        }
        MyPopupInfoData infoData = new MyPopupInfoData();
        for (ResourceResult resourceResult : (List<ResourceResult>) resourcePositionResult.getResources()) {
            if ("myPop".equals(resourceResult.getPosCode())) {
                infoData.setPopInfo(resourceResult.getSourceMaterial().get(0));
            } else if ("myFloat".equals(resourceResult.getPosCode())) {
                infoData.setFloatInfo(resourceResult.getSourceMaterial().get(0));
            }
        }
        return infoData;
    }


}
