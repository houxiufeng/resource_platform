package com.qunar.marketing.resource.platform.common.config;

import com.qunar.cloudnative.sig.executor.ExecutorServiceFacade;
import com.qunar.cloudnative.sig.executor.common.ExecutorServiceDesc;
import com.qunar.cloudnative.sig.executor.common.ExecutorServiceOption;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import qunar.tc.qtracer.QTraceWrappers;

import java.util.concurrent.*;

/**
 * @Author huihui.yan
 * @Date 2023/10/13
 * @Description
 */

@Configuration
public class ThreadPoolConfig {
    /**
     * 创建默认线程池
     *
     * @param executorKey              线程池名
     * @param rejectedExecutionHandler 拒绝策略
     * @return ExecutorService的实例，注意它是线程池代理，代理的也不一定是java原生线程池
     */
    public static ExecutorService createExecutor(String executorKey, RejectedExecutionHandler rejectedExecutionHandler) {
        //这里定义的默认值优先级会低于配置中心里的q_executor_config.properties, 如果配置文件中没有线程池会按下面默认值创建，当前是option形式定义
        ExecutorServiceDesc executorServiceDesc = ExecutorServiceDesc.of(executorKey,
                ExecutorServiceOption.Data.builder()
                        .corePoolSize(Runtime.getRuntime().availableProcessors())
                        .maximumPoolSize(Runtime.getRuntime().availableProcessors() * 3 + 4)
                        .queueSize(80)
                        .keepAliveSeconds(30).build());

        executorServiceDesc.setRejectedExecutionHandler(rejectedExecutionHandler);
        return QTraceWrappers.wrapExecutorService(ExecutorServiceFacade.getExecutorService(executorServiceDesc));
    }

    /**
     * 创建默认线程池
     *
     * @param executorKey 线程池名 如果队列满了会交给主线程消费
     * @return ExecutorService的实例，注意它是线程池代理，代理的也不一定是java原生线程池
     */
    public static ExecutorService createExecutor(String executorKey) {
        return createExecutor(executorKey, new ThreadPoolExecutor.CallerRunsPolicy());
    }


    @Bean(name = "commonScheduledExecutor")
    public ScheduledExecutorService commonScheduledExecutor() {
        return Executors.newScheduledThreadPool(3);
    }

    @Bean(name = "commonExecutor")
    public ExecutorService commonExecutor() {
        return createExecutor("commonExecutor");
    }

    @Bean(name = "identityExecutor")
    public ExecutorService identityExecutor() {
        return createExecutor("identityExecutor");
    }

    @Bean(name = "positionSortExecutor")
    public ExecutorService getPositionSortExecutor() {
        return createExecutor("positionSortExecutor");
    }

    @Bean(name = "positionDiffExecutor")
    public ExecutorService getPositionDiffExecutor() {
        return createExecutor("positionDiffExecutor");
    }

    @Bean(name = "userHistoryExecutor")
    public ExecutorService getUserHistoryExecutor() {
        return createExecutor("userHistoryExecutor");
    }

    @Bean(name = "positionLogExecutor")
    public ExecutorService getPositionLogExecutor() {
        return createExecutor("positionLogExecutor");
    }

    @Bean(name = "materialDashboardExecutor")
    public ExecutorService getMaterialDashboardExecutor() {
        return createExecutor("materialDashboardExecutor");
    }

    @Bean(name = "grbrsAsyncBatchGetExecutor")
    public ExecutorService getGrbrsAsyncBatchGetExecutor() {
        return createExecutor("grbrsAsyncBatchGetExecutor");
    }


}
