package com.qunar.marketing.resource.platform.engine.service.rule;

import com.qunar.market.exception.ServiceException;
import com.qunar.marketing.resource.platform.engine.model.RuleConfig;
import com.qunar.marketing.resource.platform.engine.model.RuleContext;
import com.qunar.marketing.resource.platform.engine.model.RuleResult;

import java.text.ParseException;
import java.util.concurrent.ExecutionException;

/**
 * @Author zichengc.li
 * @Date 2024/12/12 16:40
 * @Description 规则处理接口
 */
public interface RuleStrategy {


    /**
     * 执行规则
     *
     * @param ruleContext 规则请求上下文
     * @param ruleConfig  规则条件
     * @return
     * @throws ExecutionException
     * @throws ParseException
     * @throws ServiceException
     */
    RuleResult doExecute(RuleContext ruleContext, RuleConfig ruleConfig) throws Exception;


}
