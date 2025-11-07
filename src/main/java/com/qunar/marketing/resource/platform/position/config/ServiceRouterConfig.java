package com.qunar.marketing.resource.platform.position.config;

import com.qunar.datateam.abtest.cache.ABCacheManager;
import com.qunar.market.util.AbTestUtil;
import com.qunar.marketing.resource.platform.common.enums.DivisionTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QTableConfig;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.APP_CODE;

@Slf4j
@Component
public class ServiceRouterConfig {
    private static Map<String, List<ServiceRouter>> serviceRouterMap;

    @QTableConfig("service_router.t")
    private static void parse(List<ServiceRouter> configs) {
        try {
            Map<String, List<ServiceRouter>> map = configs.stream().collect(Collectors.groupingBy(ServiceRouter::getResourcePosCode));
            if (!map.isEmpty()) {
                serviceRouterMap = map;
            }
        } catch (Exception e) {
            log.error("parse service router config error", e);
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ServiceRouter {
        /**
         * 资源位code码
         */
        private String resourcePosCode;
        /**
         * 实验号
         */
        private String experimentNumber;
        /**
         * 实验桶
         */
        private String buckets;
        /**
         * 服务名字
         */
        private String serviceName;

        /**
         * 结果适配器service
         */
        private String adapterServiceName;
    }


    public static boolean existPosCode(String resourcePosCode) {
        return serviceRouterMap.containsKey(resourcePosCode);
    }


    /**
     * 获取服务名，先找命中AB实验的服务，否则找默认的服务(没有配置AB实验)
     *
     * @param resourcePosCode
     * @param openId
     * @param uid
     * @return
     */
    public static String findServiceName(String resourcePosCode, String openId, String uid) {
        List<ServiceRouter> serviceRouters = serviceRouterMap.get(resourcePosCode);
        if (CollectionUtils.isEmpty(serviceRouters)) {
            return null;
        }
        for (ServiceRouter serviceRouter : serviceRouters) {
            if (StringUtils.isNotBlank(serviceRouter.getExperimentNumber()) && StringUtils.isNotBlank(serviceRouter.getBuckets())) {
                if (hitABTest(serviceRouter.getExperimentNumber(), serviceRouter.getBuckets(), openId, uid)) {
                    return serviceRouter.getServiceName();
                }
            }
        }
        return serviceRouters.stream().filter(x -> StringUtils.isAllBlank(x.getExperimentNumber(), x.getBuckets())).findFirst().map(ServiceRouter::getServiceName).orElse(null);
    }


    public static String findAdapterService(String resourcePosCode, String openId, String uid) {
        List<ServiceRouter> serviceRouters = serviceRouterMap.get(resourcePosCode);
        if (CollectionUtils.isEmpty(serviceRouters)) {
            return null;
        }
        for (ServiceRouter serviceRouter : serviceRouters) {
            if (StringUtils.isNotBlank(serviceRouter.getExperimentNumber()) && StringUtils.isNotBlank(serviceRouter.getBuckets())) {
                if (hitABTest(serviceRouter.getExperimentNumber(), serviceRouter.getBuckets(), openId, uid)) {
                    return serviceRouter.getServiceName();
                }
            }
        }
        return serviceRouters.stream().filter(x -> StringUtils.isAllBlank(x.getExperimentNumber(), x.getBuckets())).findFirst().map(ServiceRouter::getAdapterServiceName).orElse(null);
    }


    private static boolean hitABTest(String experimentNumber, String buckets, String openId, String uid) {
        // 获取分流依据
        String divideType = ABCacheManager.getInstance().getDivisionType(experimentNumber);
        // 进行AB
        String value = DivisionTypeEnum.OPENID.getCode().equals(divideType) ? openId : uid;
        String bucket = AbTestUtil.getSlotId(experimentNumber, value, APP_CODE).orElse("");
        return StringUtils.isNotBlank(bucket) && buckets.contains(bucket);
    }

}
