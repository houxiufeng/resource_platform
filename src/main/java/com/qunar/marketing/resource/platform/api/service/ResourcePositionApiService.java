package com.qunar.marketing.resource.platform.api.service;

import com.google.common.collect.ImmutableMap;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.exception.ServiceException;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.model.BaseDataVO;
import com.qunar.marketing.resource.platform.api.service.adapter.CommonResultAdapterService;
import com.qunar.marketing.resource.platform.api.service.adapter.ResultAdapterService;
import com.qunar.marketing.resource.platform.position.config.ServiceRouterConfig;
import com.qunar.marketing.resource.platform.position.domain.ResourcePositionDomain;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceGroupResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Map;
import java.util.Objects;

/**
 * @Author huihui.yan
 * @Date 2025/1/20
 * @Description
 */
@Slf4j
@Service
public class ResourcePositionApiService {

    @Resource
    private ResourceProcessService resourceProcessService;

    @Resource
    private Map<String, ResultAdapterService> adapterServiceMap;


    /**
     * 根据resourceCode 查询资源位信息
     * 主要做以下工作：
     * step1：进行参数校验
     * step2：获取资源位结构
     * step3：结果封装
     *
     * @param userRequestContext
     * @return
     */
    public BaseDataVO getResourceResult(UserRequestContext userRequestContext) throws ServiceException {
        long startTime = System.currentTimeMillis();
        try {
            // 前置校验：参数校验...
            if (!preCheck(userRequestContext)) {
                QMonitor.recordOne("position_resource_pre_check_not_pass");
                return null;
            }

            // 获取资源位配置
            ResourcePositionDomain resourceConfig = resourceProcessService.findResourcePositionWithBackUp(userRequestContext.getResourcePosCode());
            if (resourceConfig == null) {
                log.error("资源位配置不存在，userName={}，identifierId={}，resourceCode={}", userRequestContext.getUserId(), userRequestContext.getDiversionIdentification(), userRequestContext.getResourcePosCode());
                QMonitor.recordOne("resource_position_not_exist", ImmutableMap.of("resourceCode", userRequestContext.getResourcePosCode()));
                return null;
            }

            // 获取资源位结果
            ResourceGroupResult resourcePositionResult = resourceProcessService.getResourcePositionResult(userRequestContext, resourceConfig);

            // 获取资源位结果适配器
            ResultAdapterService adapterService = matchResultAdapterService(userRequestContext);
            if (adapterService == null) {
                log.error("匹配资源位结果适配器为空，resourceCode={}", userRequestContext.getResourcePosCode());
                QMonitor.recordOne("match_resourceCode_adapter_is_null", ImmutableMap.of("resourceCode", userRequestContext.getResourcePosCode()));
                return null;
            }

            // 结果适配封装
            BaseDataVO adapterResult = adapterService.adapter(userRequestContext, resourcePositionResult);
            QMonitor.recordOne("position_resource_adapter_result_" + Objects.nonNull(adapterResult), ImmutableMap.of("resourceCode", userRequestContext.getResourcePosCode()));
            return adapterResult;
        } finally {
            QMonitor.recordOne("position_resource_adapter_request", ImmutableMap.of("resourceCode", userRequestContext.getResourcePosCode()));
            QMonitor.recordQuantile("position_resource_adapter_total_" + userRequestContext.getResourcePosCode(), System.currentTimeMillis() - startTime);
        }
    }


    /**
     * 前置校验，参数有效性判断
     *
     * @param userRequestContext 参数校验
     * @return
     */
    private boolean preCheck(UserRequestContext userRequestContext) {
        // 前置参数校验
        if (StringUtils.isAllBlank(userRequestContext.getUserId(), userRequestContext.getUid(), userRequestContext.getOpenId())) {
            log.error("用户基础信息为空，userRequestContext={}", JsonUtils.toJson(userRequestContext));
            QMonitor.recordOne("userId_uid_openId_all_blank");
            return false;
        }
        return true;
    }


    /**
     * 获取处理器
     *
     * @param userRequestContext 请求参数
     * @return
     */
    private ResultAdapterService matchResultAdapterService(UserRequestContext userRequestContext) {
        // 通用策略
        if (!ServiceRouterConfig.existPosCode(userRequestContext.getResourcePosCode())) {
            return adapterServiceMap.get(CommonResultAdapterService.class.getSimpleName());
        }
        // 特殊策略
        String service = ServiceRouterConfig.findAdapterService(userRequestContext.getResourcePosCode(), userRequestContext.getOpenId(), userRequestContext.getUid());
        if (StringUtils.isEmpty(service)) {
            QMonitor.recordOne("resource_position_adapter_service_is_null");
            log.error("资源位code对应的结果转换service为空，resourceCode={}", userRequestContext.getResourcePosCode());
            return null;
        }
        return adapterServiceMap.get(service);
    }


}
