package com.qunar.marketing.resource.platform.api.service.render;

import com.alibaba.fastjson.JSONObject;
import com.qunar.market.exception.ServiceException;
import com.qunar.marketing.resource.platform.engine.model.ActionExecuteResult;
import com.qunar.marketing.resource.platform.position.engine.enums.CardTypeEnum;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.enums.ResourceTypeEnum;
import com.qunar.marketing.resource.platform.position.model.vo.FourGraphOneTextVo;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @Author zichengc.li
 * @Date 2024/12/10 21:26
 * @Description 四图一文渲染器
 */
@Slf4j
@Service("FourImageOneTitleResourceRender")
public class FourImageOneTitleResourceRender extends AbstractResourceRender<FourGraphOneTextVo> {


    @Override
    public boolean check(ActionExecuteResult actionResult) {
        return ResourceTypeEnum.FOUR_GRAPH_ONE_TEXT.getCode().equals(actionResult.getStrategyConfig().getStaticType());
    }


    @Override
    public void render(UserRequestContext reqContext, ActionExecuteResult actionResult, List<JSONObject> materials, ResourceResult<FourGraphOneTextVo> renderResult) throws ServiceException {
        if ("yaoKaRightOne".equals(actionResult.getResourceConfig().getCode())) {
            materials.forEach(m -> m.put("abTest", actionResult.getResourceContext().getAbTestHits()));
        }
        renderResult.setType(CardTypeEnum.RESOURCE);
    }


}
