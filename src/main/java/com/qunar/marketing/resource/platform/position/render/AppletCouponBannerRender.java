package com.qunar.marketing.resource.platform.position.render;

import com.alibaba.fastjson.JSONObject;
import com.qunar.market.exception.ServiceException;
import com.qunar.marketing.resource.platform.position.domain.ResourcePositionDomain;
import com.qunar.marketing.resource.platform.position.engine.enums.CardTypeEnum;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.enums.ResourceTypeEnum;
import com.qunar.marketing.resource.platform.position.model.vo.AppletCouponBannerVo;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceResult;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * @author xiaokai.lin
 * @date 2024/4/19 12:30
 */
@Component
public class AppletCouponBannerRender extends AbstractStaticContentRender<AppletCouponBannerVo> {

    @Override
    public String getTypeCode() {
        return ResourceTypeEnum.APPLET_COUPON_BANNER.getCode();
    }
    @Override
    public ResourceResult render(List<JSONObject> t, ResourcePositionDomain resourcePositionDomain, UserRequestContext userRequestContext, PositionStrategyContext.ResultInfo resultInfo) throws ServiceException {
        // 构建返回对象
        ResourceResult renderResult = new ResourceResult();
        renderResult.setType(CardTypeEnum.GIFT);
        renderResult.setBackUp(false);
        renderResult.setCouponType(resultInfo.getCouponType());
        renderResult.setSourceMaterial(t);
        return renderResult;
    }
}
