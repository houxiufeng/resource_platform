package com.qunar.marketing.resource.platform.engine.service.action;

import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.engine.model.ActionResult;

/**
 * @Author zichengc.li
 * @Date 2024/12/20 10:58
 * @Description 行为策略接口
 */
public interface ActionStrategy {


    ActionResult doExecute(ActionContext actionContext) throws Exception;


}
