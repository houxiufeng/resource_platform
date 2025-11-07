package com.qunar.marketing.resource.platform.position.render;

import com.google.common.collect.Lists;
import com.qunar.market.exception.ServiceException;
import com.qunar.marketing.resource.platform.position.domain.ResourcePositionDomain;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.enums.ResourceTypeEnum;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceResult;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class RenderUtil {

    public static ResourceResult render(String staticType, String staticConfigContent, ResourcePositionDomain domain, UserRequestContext userRequestContext, PositionStrategyContext.ResultInfo resultInfo) throws ServiceException {
        AbstractStaticContentRender staticContentRender = AbstractStaticContentRender.getRenderByCode(ResourceTypeEnum.getEnumByCode(staticType).getCode());
        List imgUrlList = staticContentRender.buildDatas(staticConfigContent);
        return staticContentRender.render(imgUrlList, domain, userRequestContext, resultInfo);
    }


    public static ResourceResult  renderForBackUp(String staticType, String staticConfigContent, ResourcePositionDomain domain, UserRequestContext userRequestContext) throws ServiceException {
        AbstractStaticContentRender staticContentRender = AbstractStaticContentRender.getRenderByCode(ResourceTypeEnum.getEnumByCode(staticType).getCode());
        return staticContentRender.render(Lists.newArrayList(staticContentRender.buildData(staticConfigContent)), domain, userRequestContext, null);
    }

}
