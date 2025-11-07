package com.qunar.marketing.resource.platform.position.init;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.exception.ServiceException;
import com.qunar.marketing.resource.platform.position.domain.ResourcePositionDomain;
import com.qunar.marketing.resource.platform.position.engine.GobrsFacade;
import com.qunar.marketing.resource.platform.position.enums.PositionTypeEnum;
import com.qunar.marketing.resource.platform.position.service.ResourcePositionService;
import com.qunar.marketing.resource.platform.utils.ApplicationUtil;
import com.qunar.marketing.resource.platform.utils.GobrsUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.List;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * 活动规则系统启动初始化加载
 **/
@Component
@Slf4j
public class BizConfigRefresherComponent implements ApplicationListener<ApplicationReadyEvent> {

    @Autowired
    private GobrsFacade gobrsFacade;

    @Autowired
    private ConfigurableApplicationContext configurableApplicationContext;

    @Autowired
    private ResourcePositionService resourcePositionService;

    @Resource
    private ScheduledExecutorService commonScheduledExecutor;

    @Override
    public void onApplicationEvent(ApplicationReadyEvent event) {
        ApplicationUtil.configurableApplicationContext = configurableApplicationContext;

        resourcePositionService.cacheConsistencyCheck();
        commonScheduledExecutor.scheduleAtFixedRate(() -> init(), 0, 60, TimeUnit.SECONDS);
        commonScheduledExecutor.scheduleAtFixedRate(() -> initThreadPool(), 0, 60, TimeUnit.SECONDS);
    }

    private void initThreadPool() {
        List<ResourcePositionDomain> positionDomains = resourcePositionService.selectAllPosition();
        if (CollectionUtils.isEmpty(positionDomains)) {
            log.error("资源位为空，无需初始化线程池");
            return;
        }
        for (ResourcePositionDomain positionDomain : positionDomains) {
            PositionTypeEnum positionTypeEnum = PositionTypeEnum.getEnumByCode(positionDomain.getIsGroup());
            if (PositionTypeEnum.COMMON == positionTypeEnum) {
                String resourcePositionThreadPoolName = GobrsUtil.getPositionThreadPoolName(positionDomain.getCode());
                gobrsFacade.getOrCreateStrategyThreadPool(resourcePositionThreadPoolName);
            } else {
                String groupPosThreadPoolName = GobrsUtil.getGroupPositionThreadPoolName(positionDomain.getCode());
                //获取组资源位线程池- 有界队列、不存在则创建
                gobrsFacade.getOrCreateResourcePositionThreadPool(groupPosThreadPoolName);
            }
        }

    }

    private void init() {
        try {
            gobrsFacade.initRules();
            log.info("init rule over");
        } catch (Exception exception) {
            QMonitor.recordOne("resource.application.ready.init.gobrs.strategy.error");
            log.error("resource.application.ready.init.gobrs.strategy.error", exception);
        }
    }
}
