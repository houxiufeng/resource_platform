package com.qunar.marketing.resource.platform.position.model;

import com.alibaba.fastjson.JSONObject;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.exception.ServiceException;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.enums.ErrorEnum;
import lombok.Data;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import qunar.tc.qconfig.client.impl.QConfigTranslator;
import qunar.tc.qconfig.client.spring.QConfigField;

import java.util.ArrayList;
import java.util.List;

@Data
public class Schema {
    private String name;
    private String desc;
    //多个用逗号隔开
    private String resourceCode;
    private String activityCode;
    @QConfigField(value = FieldTranslator.class)
    private List<Field> fields;


    @Data
    public static class Field {
        public static final String MODE_MULTIPLE = "multiple";
        public static final String TYPE_INPUT = "input";
        String label;
        String name;
        String mode;
        String type;
        Boolean hide;
        Boolean required;
        String defaultValue;
        String validate;
        String placeholder;
        String extra;
        private JSONObject extendProperties;

    }

    @Slf4j
    public static class FieldTranslator extends QConfigTranslator<List<Field>> {
        @SneakyThrows
        @Override
        public List<Field> translate(String s) {
            try {
                if (StringUtils.isBlank(s)) {
                    QMonitor.recordOne("resource_module_config_fields_empty");
                    log.error("resource_module_config.t 属性fields为空");
                    return new ArrayList<>(0);
                }
                return JsonUtils.fromJson(s, JsonUtils.buildCollectionType(ArrayList.class, Field.class));
            } catch (Exception e) {
                log.error("resource_module_config.t 属性 fields 配置文件解析错误，解析内容:{}", s, e);
                QMonitor.recordOne("resource_module_config_fields_parse_error");
                throw new ServiceException(ErrorEnum.SCHEMA_DEFINE_ERROR.getCode(), ErrorEnum.SCHEMA_DEFINE_ERROR.getMessage() + ",fields解析错误");
            }

        }
    }
}
