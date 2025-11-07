package com.qunar.marketing.resource.platform.position.engine.vo;

import com.qunar.marketing.resource.platform.position.domain.PromoteActivityHistoryDomain;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class ActivityHistoryCacheInfo {
    //活动信息
    private PromoteActivityHistoryDomain activityHistoryDomain;
    //活动下的策略信息列表
    private List<PromoteActivityStrategyHistoryDomain> strategyHistoryDomains;
}
