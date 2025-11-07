package com.qunar.marketing.resource.platform.position.service;


import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.api.CompletableFutureTemplate;
import com.qunar.market.exception.ServiceException;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.config.ResourcePropertyConfig;
import com.qunar.marketing.resource.platform.common.enums.ErrorEnum;
import com.qunar.marketing.resource.platform.common.support.RedisManager;
import com.qunar.marketing.resource.platform.position.config.ServiceRouterConfig;
import com.qunar.marketing.resource.platform.position.domain.ResourcePositionDomain;
import com.qunar.marketing.resource.platform.position.engine.GobrsFacade;
import com.qunar.marketing.resource.platform.position.engine.PositionDeliveryProcessor;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.enums.PositionTypeEnum;
import com.qunar.marketing.resource.platform.position.enums.ResourcePopEnum;
import com.qunar.marketing.resource.platform.position.model.vo.ContentCommonConfigVo;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceGroupResult;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceResult;
import com.qunar.marketing.resource.platform.utils.GobrsUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.stream.Collectors;

import static com.qunar.marketing.resource.platform.common.constants.RedisConstant.*;
import static com.qunar.marketing.resource.platform.common.util.CommonUtils.getWhiteUserKey;

@Slf4j
@Component
public class ClientDeliveryManager<T extends ContentCommonConfigVo> {

    @Resource
    private RedisManager redisManager;

    @Autowired
    private GobrsFacade gobrsFacade;

    @Autowired
    private ResourcePositionService positionService;

    @Autowired
    private PositionDeliveryProcessor positionDeliveryProcessor;

    @Autowired
    private Map<String, ProtocolConversionService> protocolConversionServiceMap;

    /**
     * 处理投放请求
     */
    public Object getProtocolConversionResult(UserRequestContext userRequestContext) throws ServiceException {
        long start = System.currentTimeMillis();
        String resourcePosCode = userRequestContext.getResourcePosCode();
        try {
            String service = ServiceRouterConfig.findServiceName(resourcePosCode, userRequestContext.getOpenId(), userRequestContext.getUid());
            if (service == null) {
                QMonitor.recordOne("resource_protocol_conversion_enum_get_null");
                log.error("资源位协议转换获取枚举为空 参数：{}", JsonUtils.toJson(userRequestContext));
                throw new ServiceException(ErrorEnum.PROTOCOL_CONVERSION_ENUM_NULL.getCode(), ErrorEnum.PROTOCOL_CONVERSION_ENUM_NULL.getMessage());
            }
            ProtocolConversionService protocolConversionService = protocolConversionServiceMap.get(service);
            if (protocolConversionService == null) {
                QMonitor.recordOne("resource_protocol_conversion_service_get_null");
                log.error("资源位协议转换获取实现类为空 参数：{}", JsonUtils.toJson(userRequestContext));
                throw new ServiceException(ErrorEnum.PROTOCOL_CONVERSION_SERVICE_NULL.getCode(), ErrorEnum.PROTOCOL_CONVERSION_SERVICE_NULL.getMessage());
            }
            return protocolConversionService.protocolConversion(userRequestContext);
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            log.error("get_protocol_conversion_result_error, userContext:{}", JsonUtils.toJson(userRequestContext), e);
            QMonitor.recordOne("get_protocol_conversion_result_error", ImmutableMap.of("posCode", resourcePosCode));
        } finally {
            //tag不支持p98, 这里通过拼接的方式变相支持P98,这种方式不适合指标特别多的情况。
            QMonitor.recordQuantile("get_protocol_conversion_result_total_" + resourcePosCode, System.currentTimeMillis() - start);
        }
        return null;
    }

    /**
     * 处理投放请求
     */
    public ResourceGroupResult<T> getResourceGroupResult(UserRequestContext userRequestContext) throws ServiceException{
        long start = System.currentTimeMillis();
        String resourcePosCode = userRequestContext.getResourcePosCode();
        try {
            ResourcePositionDomain targetResourcePosition = positionService.findResourcePosition(resourcePosCode);
            preProcessCheck(userRequestContext, targetResourcePosition);
            //普通资源位
            if (PositionTypeEnum.COMMON.getCode().equals(targetResourcePosition.getIsGroup())) {
                return positionDeliveryProcessor.processClientDeliveryRequest(userRequestContext, targetResourcePosition);
            }

            //资源位组
            List<String> posResourceCodes = Lists.newArrayList(targetResourcePosition.getGroupResourceCodes().split(","));
            String groupPosThreadPoolName = GobrsUtil.getGroupPositionThreadPoolName(targetResourcePosition.getCode());
            ExecutorService groupPositionThreadPool = gobrsFacade.getOrCreateResourcePositionThreadPool(groupPosThreadPoolName);

            List<CompletableFuture<ResourceGroupResult<T>>> futureWrappers = posResourceCodes.stream().map(posCode -> CompletableFutureTemplate.orTimeout(CompletableFuture.supplyAsync(() ->
                                    asyncResourcePosition(userRequestContext, posCode)
                            , groupPositionThreadPool), Duration.ofMillis(ResourcePropertyConfig.groupItemTimeout))
                    .exceptionally(timeout -> {
                        QMonitor.recordOne("group_item_get_timeout", ImmutableMap.of("posCode", posCode));
                        log.error("group_item_get_timeout posCode:{}, msg:{}", posCode, timeout.getMessage());
                        return null;
                    })).collect(Collectors.toList());
            // 等待所有任务执行完毕
            List<ResourceResult<T>> resources = futureWrappers.stream()
                    .map(CompletableFuture::join)
                    .filter(Objects::nonNull)
                    .filter(x -> CollectionUtils.isNotEmpty(x.getResources()))
                    .flatMap(x -> x.getResources().stream())
                    .collect(Collectors.toList());

            checkGroupResult(resources, posResourceCodes, targetResourcePosition, userRequestContext.getUserName());

            ResourceGroupResult<T> resourceGroupResult = new ResourceGroupResult<>();
            resourceGroupResult.setResources(resources);
            resourceGroupResult.setGroupBackUpImage(targetResourcePosition.getGroupBackImage());
            return resourceGroupResult;
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            log.error("get_resource_group_result_error, userContext:{}", JsonUtils.toJson(userRequestContext), e);
            QMonitor.recordOne("get_resource_group_result_error", ImmutableMap.of("posCode", resourcePosCode));
        } finally {
            QMonitor.recordQuantile("get_resource_group_result_total_" + resourcePosCode, System.currentTimeMillis() - start);
        }
        return null;
    }

    private ResourceGroupResult<T> asyncResourcePosition(UserRequestContext userRequestContext, String posCode) {
        long start = System.currentTimeMillis();
        UserRequestContext context = new UserRequestContext();
        try {
            BeanUtils.copyProperties(userRequestContext, context);
            context.setResourcePosCode(posCode);
            return positionDeliveryProcessor.processClientDeliveryRequest(context, positionService.findResourcePosition(posCode));
        } catch (Exception e) {
            QMonitor.recordOne("group_item_get_error", ImmutableMap.of("posCode", posCode));
            log.error("group_item_get_error userRequestContext:{}", JsonUtils.toJson(context), e);
            return null;
        } finally {
            QMonitor.recordQuantile("get_resource_group_result_total_" + posCode, System.currentTimeMillis() - start);
        }
    }

    /**
     * 前置校验
     * @param userRequestContext     用户信息
     * @param targetResourcePosition 资源位信息
     * @throws ServiceException      业务异常
     */
    private void preProcessCheck(UserRequestContext userRequestContext, ResourcePositionDomain targetResourcePosition) throws ServiceException {
        if (StringUtils.isAllBlank(userRequestContext.getUserId(), userRequestContext.getUid(), userRequestContext.getOpenId())) {
            QMonitor.recordOne("userId_uid_openid_is_all_blank");
            throw new ServiceException(ErrorEnum.PARAM_ERROR.getCode(), ErrorEnum.PARAM_ERROR.getMessage());
        }
        // 是否为弹窗资源位
        String type = targetResourcePosition.getType();
        ResourcePopEnum enumByCode = ResourcePopEnum.getEnumByCode(type);
        if (!ResourcePopEnum.POP_RESOURCE.equals(enumByCode)) {
            return;
        }
        // 白名单跳过频控
        String userSeq = userRequestContext.getDiversionIdentification();
        String redisKey = getWhiteUserKey(userSeq);
        if (redisManager.exists(redisKey)) {
            return;
        }
        // 判断PV的次数
        String pvTag = userRequestContext.getPvTag();
        String code = targetResourcePosition.getCode();
        Integer pvCount = targetResourcePosition.getPvCount();
        String userId = userRequestContext.getDiversionIdentification();
        String pvKey = String.format(PV_LIMIT_KEY, code, userId, pvTag);
        if (pvCount != null && pvCount != 0 && redisManager.exists(pvKey) && Integer.parseInt(redisManager.get(pvKey)) >= pvCount) {
            log.info("pv_count_exceed_limit, userId:{}", userId);
            QMonitor.recordOne("pv_count_exceed_limit");
            throw new ServiceException(ErrorEnum.PV_COUNT_EXCEED_LIMIT.getCode(), ErrorEnum.PV_COUNT_EXCEED_LIMIT.getMessage());
        }
        // 判断频次的次数
        Integer count = targetResourcePosition.getCount();
        String freqKey = String.format(RESOURCE_FREQ_LIMIT_KEY, code, userId);
        if (count != null && count != 0 && redisManager.exists(freqKey) && Integer.parseInt(redisManager.get(freqKey)) >= count) {
            log.info("freq_count_exceed_limit, userId:{}", userId);
            QMonitor.recordOne("freq_count_exceed_limit");
            throw new ServiceException(ErrorEnum.FREQUENCY_COUNT_EXCEED_LIMIT.getCode(), ErrorEnum.FREQUENCY_COUNT_EXCEED_LIMIT.getMessage());
        }
    }

    // 判断资源位组下面的资源位是否都返回
    private void checkGroupResult(List<ResourceResult<T>> resources, List<String> posResourceCodes, ResourcePositionDomain targetResourcePosition, String userName) throws ServiceException {
        if (resources.size() != posResourceCodes.size() && !allowedMissingCode(posResourceCodes, resources)) {
            List<String> collect = resources.stream().map(x -> x.getPosCode()).collect(Collectors.toList());
            String missingPosCodes = posResourceCodes.stream().filter(x -> !collect.contains(x)).collect(Collectors.joining(","));
            QMonitor.recordOne("resource_group_one_of_get_null", ImmutableMap.of("posCode", targetResourcePosition.getCode()));
            log.info("resource_group_one_of_get_null missingPosCodes:{}, userName:{}", missingPosCodes, userName);
            throw new ServiceException(ErrorEnum.RESOURCE_GROUP_ONE_OF_GET_NULL.getCode(), "资源位组缺失:" + missingPosCodes);
        }
    }

    /**
     * 新版金刚位允许大促条可以为空
     * 弹框中，浮标可以为空
     * @param posResourceCodes
     * @param resources
     * @return
     */
    private boolean allowedMissingCode(List<String> posResourceCodes, List<ResourceResult<T>> resources) {
        List<String> collect = resources.stream().map(x -> x.getPosCode()).collect(Collectors.toList());
        return posResourceCodes.stream().anyMatch(x -> !collect.contains(x) && ResourcePropertyConfig.allowdMissingCodes.contains(x));
    }

}
