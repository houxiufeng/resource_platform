package com.qunar.marketing.resource.platform.position.service.identity;

import com.qunar.marketing.resource.platform.engine.model.RuleContext;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;

import java.util.List;

/**
 * 基础的身份校验
 *
 * @author xiaokai.lin
 * @date 2024/11/22 16:18
 */
public interface BaseIdentityService {

    /**
     * 校验身份
     *
     * @param strategyParam   策略参数
     * @param inputIdentities 查询身份
     * @return 命中身份
     */
    List<String> checkIdentity(PositionStrategyContext strategyParam, List<String> inputIdentities);


    /**
     * 校验身份
     *
     * @param ruleContext     策略参数
     * @param inputIdentities 查询身份
     * @return 命中身份
     */
    List<String> checkIdentity(RuleContext ruleContext, List<String> inputIdentities);


}
