package com.qunar.marketing.resource.platform.engine.service.action.extractor;

import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.engine.model.ActionResult;

/**
 * @Author zichengc.li
 * @Date 2025/3/20 11:51
 * @Description
 */
public interface ExtractorHandleStrategy<R> {


    ActionResult handle(ActionContext actionContext, R r);


}
