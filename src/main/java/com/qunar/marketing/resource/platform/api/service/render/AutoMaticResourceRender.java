package com.qunar.marketing.resource.platform.api.service.render;

import com.alibaba.fastjson.JSONObject;
import com.qunar.market.exception.ServiceException;
import com.qunar.marketing.resource.platform.engine.model.ActionExecuteResult;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.enums.PutInEnum;
import com.qunar.marketing.resource.platform.position.model.vo.ContentCommonConfigVo;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceResult;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @Author zichengc.li
 * @Date 2024/12/24 10:35
 * @Description 自动化投放渲染器
 */
@Service("AutoMaticResourceRender")
public class AutoMaticResourceRender extends AbstractResourceRender<ContentCommonConfigVo> {


    @Override
    public boolean check(ActionExecuteResult actionResult) {
        return PutInEnum.AUTO.getCode().equals(actionResult.getActivityConfig().getAutomatic());
    }


    @Override
    public void render(UserRequestContext reqContext, ActionExecuteResult actionResult, List<JSONObject> materials, ResourceResult<ContentCommonConfigVo> renderResult) throws ServiceException {
        // 给自动化投放的素材跳转链接加，&resourceCoe=端+code码，用于统计不同素材跳转同意落地页的情况
        materials.forEach(m -> m.put("jumpUrl", m.getString("jumpUrl") + "&resourceCode=" + actionResult.getResourceConfig().getCode()));
    }


}
