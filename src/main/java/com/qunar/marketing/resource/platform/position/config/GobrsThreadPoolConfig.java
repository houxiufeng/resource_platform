package com.qunar.marketing.resource.platform.position.config;

import com.gobrs.async.core.threadpool.GobrsAsyncThreadPoolFactory;
import com.gobrs.async.core.threadpool.GobrsThreadPoolConfiguration;
import com.qunar.cloudnative.sig.executor.ExecutorServiceFacade;
import com.qunar.cloudnative.sig.executor.common.ExecutorServiceDesc;
import com.qunar.cloudnative.sig.executor.common.ExecutorServiceOption;
import org.springframework.context.annotation.Configuration;
import qunar.tc.qtracer.QTraceWrappers;

import java.util.concurrent.ThreadPoolExecutor;

@Configuration
public class GobrsThreadPoolConfig extends GobrsThreadPoolConfiguration {

    @Override
    protected void doInitialize(GobrsAsyncThreadPoolFactory factory) {
        /**
         * 自定义线程池
         */
        ExecutorServiceDesc executorServiceDesc = ExecutorServiceDesc.of("gobrs-engine-thread-pool",
                ExecutorServiceOption.Data.builder()
                        .corePoolSize(20)
                        .maximumPoolSize(200)
                        .queueSize(80)
                        .keepAliveSeconds(30).build());

        executorServiceDesc.setRejectedExecutionHandler(new ThreadPoolExecutor.AbortPolicy());
        factory.setDefaultThreadPoolExecutor(QTraceWrappers.wrapExecutorService(ExecutorServiceFacade.getExecutorService(executorServiceDesc)));
    }
}

