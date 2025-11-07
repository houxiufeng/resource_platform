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
 * @Date 2024/12/24 14:20
 * @Description 通用渲染器
 */
@Slf4j
@Service("CommonResourceRender")
public class CommonResourceRender extends AbstractResourceRender<ContentCommonConfigVo> {


    @Override
    public boolean check(ActionExecuteResult actionResult) {
        return false;
    }


    @Override
    public void render(UserRequestContext reqContext, ActionExecuteResult actionResult, List<JSONObject> materials, ResourceResult<ContentCommonConfigVo> renderResult) throws ServiceException {
        renderResult.setType(CardTypeEnum.RESOURCE);
    }


}
