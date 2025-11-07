package com.qunar.marketing.resource.platform.api.service.validator;

import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.position.config.ResourceModuleConfig;
import com.qunar.marketing.resource.platform.position.model.Schema;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.validate.AbstractQTableValidator;
import qunar.tc.qconfig.client.validate.ValidateQRow;
import qunar.tc.qconfig.client.validate.ValidateQTable;

import java.util.*;
import java.util.stream.Collectors;


/**
 * resource_module_config.t 配置文件校验
 */
@Slf4j
@Service
public class ResourceModuleValidateService extends AbstractQTableValidator {

    @Override
    protected void doValidate(ValidateQTable table) {
        Collection<ValidateQRow> rows = table.rows();
        for (ValidateQRow row : rows) {
            String name = row.get("name").value();
            if (StringUtils.isBlank(name)) {
                row.error("name不能为空");
                break;
            }

            if (StringUtils.isBlank(row.get("desc").value())) {
                row.error("模型描述不能为空");
                break;
            }

            String fields = row.get("fields").value();
            if (StringUtils.isBlank(fields)) {
                row.error("模型字段不能为空");
                break;
            }

            if (ResourceModuleConfig.frozenMap.containsKey(name)) {
                //校验字段是否与预设的一致, 预设的字段是不可变的
                List<Schema.Field> currentFields = JsonUtils.fromJson(fields, JsonUtils.buildCollectionType(ArrayList.class, Schema.Field.class));
                List<Schema.Field> frozenFields = JsonUtils.fromJson(ResourceModuleConfig.frozenMap.get(name), JsonUtils.buildCollectionType(ArrayList.class, Schema.Field.class));
                if (!CollectionUtils.isEqualCollection(currentFields, frozenFields)) {
                    row.error(name + "不能修改");
                    break;
                }
                if (StringUtils.isNotBlank(row.get("resourceCode").value())) {
                    row.error(name + "是公共模型，不能属于某个资源位");
                    break;
                };
                if (StringUtils.isNotBlank(row.get("activityCode").value())) {
                    row.error(name + "是公共模型，不能属于某个活动");
                    break;
                }
            }
        }

        Set<String> names = rows.stream().map(x -> x.get("name").value()).collect(Collectors.toSet());
        if (names.size() != rows.size()) {
            Map<String, Long> nameMap = rows.stream().collect(Collectors.groupingBy(x -> x.get("name").value(), Collectors.counting()));
            nameMap.entrySet().stream().filter(x -> x.getValue() > 1).forEach(x -> log.error(x.getKey() + "模型名字不能重复"));
            table.error("模型名称不能重复");
        }
        if (!names.containsAll(ResourceModuleConfig.frozenMap.keySet())) {
            table.error("预设模型不能修改");
        }
    }
}
