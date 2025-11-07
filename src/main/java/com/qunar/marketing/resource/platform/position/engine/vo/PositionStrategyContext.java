package com.qunar.marketing.resource.platform.position.engine.vo;

import com.google.common.collect.Lists;
import com.qunar.marketing.resource.platform.common.enums.IdentityEnum;
import com.qunar.marketing.resource.platform.common.model.CouponData;
import com.qunar.marketing.resource.platform.position.demo.StrategyInstanceConfig;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityHistoryDomain;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.domain.ResourcePositionDomain;
import com.qunar.marketing.resource.platform.position.enums.FreqTypeEnum;
import com.qunar.marketing.resource.platform.position.engine.action.sort.ResourceSort;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.util.HashMap;
import java.util.List;
import java.util.Map;


@NoArgsConstructor
@Data
@ToString(callSuper = true)
public class PositionStrategyContext extends StrategyContext {

    //用户请求上下文
    private UserRequestContext userRequestContext;
    //配置相关
    private ConfigInfo configInfo = new ConfigInfo();
    //结果相关
    private ResultInfo resultInfo = new ResultInfo();

    @Data
    @NoArgsConstructor
    public static class ConfigInfo {

        //资源位信息
        private ResourcePositionDomain resourcePositionDomain;
        //活动信息
        private PromoteActivityHistoryDomain promoteActivityHistoryDomain;
        /**
         * 原始活动策略
         */
        private PromoteActivityStrategyHistoryDomain originActivityStrategy;
        /**
         * 替换后的策略
         */
        private PromoteActivityStrategyHistoryDomain promoteActivityStrategyHistoryDomain;

        private Map<Object, StrategyInstanceConfig> taskConfig;

    }

    @Data
    @NoArgsConstructor
    public static class ResultInfo {

        public Map<String, Object> preBeansResult = new HashMap<>();

        private Map<String, Long> activityStrategyIdMap = new HashMap<>();

        private PromoteActivityStrategyHistoryDomain originActivityStrategy;

        private PromoteActivityHistoryDomain finalActivityHistoryDomain;

        private PromoteActivityStrategyHistoryDomain finalStrategyHistoryDomain;

        private Map<String, String> abTestHits;

        private List<String> identityEnums;

        private CouponCenterInfo couponCenterInfo;

        private CtrSortInfo ctrSortInfo;

        private FreqInfo freqInfo;

        private Boolean isLoginPop;

        private String intentionBiz;

        private String belongBiz;

        private String strategy;

        private String couponType;

        private String interfaceCallResult;

        private RemotePopControl remotePopControl;

        private List<SortInfo> sortInfos;

        private CouponData couponData;

        public void addSortInfo(SortInfo sortInfo) {
            if (sortInfos == null) {
                sortInfos = Lists.newArrayList();
            }
            sortInfos.add(sortInfo);
        }

    }

    @Data
    @Builder
    public static class CtrSortInfo {

        private Boolean isSort;

        private Double threshold;

        private List<String> subjectList;
    }

    @Data
    @Builder
    public static class SortInfo {
        private ResourceSort resourceSort;
        private String intentionBizLine;
        private String userName;
        private Long strategyId;
        private String biz;
    }

    @Data
    @Builder
    public static class CouponCenterInfo {

        private Integer couponTotal;

        private Double maxValue;
    }

    @Data
    @Builder
    public static class FreqInfo {

        private Integer materialFreqDay;

        private Integer materialFreqTimes;

        /**
         * 弹窗类型（1：原弹窗，2：新弹窗）
         */
        private FreqTypeEnum freqType;
    }

    @Data
    @Builder
    public static class RemotePopControl {

        private String userName;
        //页面名称
        private String page;
        //弹窗名称
        private String pop;
    }

}
