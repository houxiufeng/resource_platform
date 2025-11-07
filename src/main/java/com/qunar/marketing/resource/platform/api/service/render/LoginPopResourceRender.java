package com.qunar.marketing.resource.platform.api.service.render;

import com.alibaba.fastjson.JSONObject;
import com.qunar.market.exception.ServiceException;
import com.qunar.marketing.resource.platform.engine.model.ActionExecuteResult;
import com.qunar.marketing.resource.platform.position.engine.enums.CardTypeEnum;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.model.vo.ContentCommonConfigVo;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @Author zichengc.li
 * @Date 2024/12/10 21:06
 * @Description 登录弹窗渲染器
 */
@Slf4j
@Service("LoginPopResourceRender")
public class LoginPopResourceRender extends AbstractResourceRender<ContentCommonConfigVo> {


    @Override
    public boolean check(ActionExecuteResult actionResult) {
        return CardTypeEnum.LOGIN.equals(actionResult.getResourceContext().getCardTypeEnum());
    }


    @Override
    public void render(UserRequestContext reqContext, ActionExecuteResult actionResult, List<JSONObject> materials, ResourceResult<ContentCommonConfigVo> renderResult) throws ServiceException {
        renderResult.setType(CardTypeEnum.LOGIN);
    }


}
