package com.qunar.marketing.resource.platform.position.engine;

import com.gobrs.async.core.TaskSupport;
import com.gobrs.async.core.task.AsyncTask;
import com.google.common.collect.ImmutableMap;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.marketing.resource.platform.position.engine.vo.StrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.StrategyResult;
import lombok.extern.slf4j.Slf4j;
import qunar.tc.qtracer.QTracer;

import java.util.Optional;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.TRACE_TC_ROUTING_KEY;

@Slf4j
public abstract class AbstractBizStrategy<P extends StrategyContext, R extends StrategyResult> extends AsyncTask<P, R> implements BizStrategy<P, R> {

    @Override
    public R task(P strategyContext, TaskSupport taskSupport) {
        try {
            QMonitor.recordOne("do_execute_task", ImmutableMap.of("taskName", this.getClass().getSimpleName()));
            doExecute(strategyContext);
        } catch (Throwable ex) {
            QMonitor.recordOne("do_execute_task_error");
            log.error("规则链名称: " + strategyContext.getRuleName() + " 策略执行失败 名称:" + this.getName() + " 类型:" + this.getClass().getSimpleName(), ex);
            throw ex;
        }
        return null;
    }


    protected abstract R doExecute(P strategyContext);


}
