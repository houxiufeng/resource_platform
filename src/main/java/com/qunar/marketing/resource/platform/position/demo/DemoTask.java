package com.qunar.marketing.resource.platform.position.demo;

import com.gobrs.async.core.TaskSupport;
import com.gobrs.async.core.anno.Task;
import com.gobrs.async.core.task.AsyncTask;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyResult;

@Task("demoTask")
public class DemoTask extends AsyncTask<PositionStrategyContext, PositionStrategyResult> {

    @Override
    public PositionStrategyResult task(PositionStrategyContext param, TaskSupport taskSupport) {
        PositionStrategyResult result = new PositionStrategyResult();
        result.setExecSuccess(true);
        result.setResult(true);
        result.setExecSuccess(true);
        return result;
    }
}
