package com.qunar.marketing.resource.platform.position.config;

import com.google.common.collect.Lists;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.exception.ServiceException;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.enums.ErrorEnum;
import com.qunar.marketing.resource.platform.position.model.Schema;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QMapConfig;
import qunar.tc.qconfig.client.spring.QTableConfig;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static com.qunar.marketing.resource.platform.common.util.CommonUtils.splitStr;

@Slf4j
@Component
public class ResourceModuleConfig {

    private static List<Schema> schemas = Lists.newArrayList();
    public static  Map<String, String> frozenMap;
    @QMapConfig(value = "pos_activity_config.properties", key = "frozenSchemas", defaultValue = "oneGraphOneText,oneGraphTwoText,oneGraphFiveText,oneGraphFourText,twoGraphTwoText,fourGraphOneText,singleGraph,twoGraph")
    public static Set<String> frozenSchemas;

    @QTableConfig("resource_module_config.t")
    private void onChange(List<Schema> schemas) throws ServiceException {
        try {
            this.schemas = schemas;
            frozenMap = schemas.stream().filter(schema -> frozenSchemas.contains(schema.getName())).collect(Collectors.toMap(Schema::getName, x -> JsonUtils.toJson(x.getFields())));
        } catch (Exception e) {
            log.error("load_module_config_error", e);
            QMonitor.recordOne("load_module_config_error");
            throw new ServiceException(ErrorEnum.SCHEMA_DEFINE_ERROR.getCode(), ErrorEnum.SCHEMA_DEFINE_ERROR.getMessage());
        }

    }


    public static Schema findSchema(String positionCode, String activityCode, String schemaName) {
        return findSchemas(positionCode, activityCode).stream().filter(schema -> schema.getName().equals(schemaName)).findFirst().orElse(null);
    }

    public static Schema findSchema(String schemaName) {
        return schemas.stream().filter(schema -> schema.getName().equals(schemaName)).findFirst().orElse(null);
    }

    public static List<Schema> findSchemas(String positionCode, String activityCode) {
        return schemas.stream().filter(schema -> StringUtils.isBlank(schema.getResourceCode())
                || ((splitStr(schema.getResourceCode()).contains(positionCode)) && StringUtils.isBlank(schema.getActivityCode()))
                || ((splitStr(schema.getResourceCode()).contains(positionCode)) && Objects.equals(schema.getActivityCode(), activityCode))
        ).collect(Collectors.toList());
    }


}
