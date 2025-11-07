package com.qunar.marketing.resource.platform.api.service.render;

import com.alibaba.fastjson.JSONObject;
import com.qunar.market.exception.ServiceException;
import com.qunar.marketing.resource.platform.engine.model.ActionExecuteResult;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.model.vo.ContentCommonConfigVo;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceResult;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @Author zichengc.li
 * @Date 2024/12/10 19:37
 * @Description 渲染器抽象类
 */
@Service
public abstract class AbstractResourceRender<R extends ContentCommonConfigVo> {


    /**
     * 渲染器条件校验
     *
     * @param actionResult
     * @return
     */
    public abstract boolean check(ActionExecuteResult actionResult);


    /**
     * 开始渲染
     *
     * @param reqContext
     * @param actionResult
     * @param materials
     * @param renderResult
     * @return
     * @throws ServiceException
     */
    public abstract void render(UserRequestContext reqContext, ActionExecuteResult actionResult, List<JSONObject> materials, ResourceResult<R> renderResult) throws ServiceException;


}
