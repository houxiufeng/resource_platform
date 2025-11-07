package com.qunar.marketing.resource.platform.position.engine;

import com.qunar.market.exception.ServiceException;

import java.util.concurrent.ExecutorService;

public interface GobrsFacade {

    boolean ruleExist(String ruleName);

    /**
     * 动态创建新的AsyncTask Bean对象
     */
    Object dynamicCopyAsyncTask(String originBeanName, String newBeanName);


    void loadRule(String activityCode, Integer version, Boolean force);

    String getRuleExpression(String ruleName);

    ExecutorService getOrCreateStrategyThreadPool(String poolName);
    /**
     * 创建资源位资源池
     * */
    ExecutorService getOrCreateResourcePositionThreadPool(String poolName);

    void initRules() throws ServiceException;

}
