package com.qunar.marketing.resource.platform.engine.model;

import com.google.common.collect.Maps;
import com.qunar.marketing.resource.platform.common.model.CouponData;
import com.qunar.marketing.resource.platform.position.engine.enums.CardTypeEnum;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * @Author zichengc.li
 * @Date 2024/12/24 21:32
 * @Description 资源位上下文
 */
@Data
@NoArgsConstructor
public class ResourceContext {

    private Boolean isLoginPop;

    private String strategy;

    private String couponType;

    private String intentionBiz;

    private String belongBiz;

    private CouponData couponData;

    /**
     * 是否跳过行为策略，默认false：不跳过行为
     */
    private boolean skipAction = false;

    private String interfaceCallResult;

    private CardTypeEnum cardTypeEnum;

    private Map<String, String> abTestHits;

    private PositionStrategyContext.FreqInfo freqInfo;

    private List<String> identityEnumList;

    private PositionStrategyContext.RemotePopControl remotePopControl;

    private Map<Long, ActionExtractor> actionExtractorMap = Maps.newConcurrentMap();

}
