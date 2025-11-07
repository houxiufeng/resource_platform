package com.qunar.marketing.resource.platform.engine.service.action;

import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.engine.model.ActionExtractor;
import com.qunar.marketing.resource.platform.engine.model.ActionResult;
import com.qunar.marketing.resource.platform.engine.service.action.extractor.ExtractorHandleStrategy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Map;

/**
 * @Author zichengc.li
 * @Date 2025/3/20 11:49
 * @Description
 */
@Slf4j
@Service("extractorAction")
public class ExtractorActionStrategy<R> extends AbstractActionStrategy {


    @Resource
    private Map<String, ExtractorHandleStrategy<R>> extractorHandleStrategyMap;


    @Override
    public ActionResult doExecute(ActionContext actionContext) throws Exception {
        // 获取提取器配置（从上下文中获取）
        ActionExtractor actionExtractor = actionContext.getResourceContext().getActionExtractorMap().get(actionContext.getStrategyConfig().getId());

        // 获取提取器策略
        ExtractorHandleStrategy<R> extractorHandleStrategy = extractorHandleStrategyMap.get(actionExtractor.getExtractorName());

        // 执行策略
        return extractorHandleStrategy.handle(actionContext, (R) actionExtractor.getResult());

    }


}
