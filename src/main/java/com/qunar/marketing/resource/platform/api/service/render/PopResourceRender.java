package com.qunar.marketing.resource.platform.api.service.render;

import com.alibaba.fastjson.JSONObject;
import com.qunar.market.exception.ServiceException;
import com.qunar.marketing.resource.platform.engine.model.ActionExecuteResult;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.model.vo.ContentCommonConfigVo;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

/**
 * @Author zichengc.li
 * @Date 2025/2/27 13:54
 * @Description 弹窗渲染器
 */
@Slf4j
@Service("PopResourceRender")
public class PopResourceRender extends AbstractResourceRender<ContentCommonConfigVo> {


    @Override
    public boolean check(ActionExecuteResult actionResult) {
        return Objects.nonNull(actionResult.getResourceContext().getCardTypeEnum());
    }


    @Override
    public void render(UserRequestContext reqContext, ActionExecuteResult actionResult, List<JSONObject> materials, ResourceResult<ContentCommonConfigVo> renderResult) throws ServiceException {
        renderResult.setType(actionResult.getResourceContext().getCardTypeEnum());
    }


}
