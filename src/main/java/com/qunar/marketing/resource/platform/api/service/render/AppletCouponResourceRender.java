package com.qunar.marketing.resource.platform.api.service.render;

import com.alibaba.fastjson.JSONObject;
import com.qunar.market.exception.ServiceException;
import com.qunar.marketing.resource.platform.engine.model.ActionExecuteResult;
import com.qunar.marketing.resource.platform.position.engine.enums.CardTypeEnum;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.enums.ResourceTypeEnum;
import com.qunar.marketing.resource.platform.position.model.vo.AppletCouponBannerVo;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @Author zichengc.li
 * @Date 2024/12/10 21:26
 * @Description 小程序券渲染器
 */
@Slf4j
@Service("AppletCouponResourceRender")
public class AppletCouponResourceRender extends AbstractResourceRender<AppletCouponBannerVo> {


    @Override
    public boolean check(ActionExecuteResult actionResult) {
        return ResourceTypeEnum.APPLET_COUPON_BANNER.getCode().equals(actionResult.getStrategyConfig().getStaticType());
    }


    @Override
    public void render(UserRequestContext reqContext, ActionExecuteResult actionResult, List<JSONObject> materials, ResourceResult<AppletCouponBannerVo> renderResult) throws ServiceException {
        // 构建返回对象
        renderResult.setType(CardTypeEnum.GIFT);
        renderResult.setCouponType(actionResult.getResourceContext().getCouponType());
    }


}
