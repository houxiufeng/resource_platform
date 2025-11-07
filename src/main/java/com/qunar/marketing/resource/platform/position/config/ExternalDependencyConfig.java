package com.qunar.marketing.resource.platform.position.config;

import com.qunar.marketing.resource.platform.position.model.vo.OptionVo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QTableConfig;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Component
public class ExternalDependencyConfig {
    @QTableConfig("external_dependency_config.t")
    private static List<ExternalDependencyData> externalDependencyList;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ExternalDependencyData {
        /**
         * 服务名
         */
        private String serviceName;
        /**
         * 描述
         */
        private String description;
        /**
         * 资源位列表
         */
        private List<String> resourceCodes;
    }

    public static List<OptionVo.Option> getOptions(String resourceCode) {
        return externalDependencyList.stream().filter(s -> CollectionUtils.isEmpty(s.getResourceCodes()) || s.getResourceCodes().contains(resourceCode))
                .map(s -> OptionVo.Option.builder().label(s.getDescription()).value(s.getServiceName()).build())
                .collect(Collectors.toList());
    }


}
