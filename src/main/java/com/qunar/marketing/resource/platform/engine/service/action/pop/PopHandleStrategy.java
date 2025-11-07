package com.qunar.marketing.resource.platform.engine.service.action.pop;

import com.qunar.marketing.resource.platform.engine.model.ActionContext;

/**
 * @Author zichengc.li
 * @Date 2025/2/27 14:36
 * @Description
 */
public interface PopHandleStrategy<R> {


    /**
     * 获取弹窗基础数据（三方接口...）
     *
     * @param actionContext 行为请求上下文
     * @return 弹窗基础数据
     */
    R fetchPopBasic(ActionContext actionContext);


    /**
     * 构造弹窗返回结果
     *
     * @param actionContext 行为请求上下文
     * @param result        弹窗基础数据
     * @return
     */
    String buildPopResult(ActionContext actionContext, R result);


}
