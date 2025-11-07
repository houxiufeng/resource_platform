package com.qunar.marketing.resource.platform.manager.enums;

import com.qunar.marketing.resource.platform.manager.model.SelectOptionParam;
import com.qunar.marketing.resource.platform.position.config.ReplaceStrategyOptionConfig;
import com.qunar.marketing.resource.platform.position.config.ResourceModuleConfig;
import com.qunar.marketing.resource.platform.position.config.StaticParamStrategyConfig;
import com.qunar.marketing.resource.platform.position.model.Schema;
import com.qunar.marketing.resource.platform.position.model.vo.OptionVo;
import com.qunar.marketing.resource.platform.position.service.ActivityService;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @author xiaokai.lin
 * @date 2025/1/17 14:03
 */

@Slf4j
@Getter
@AllArgsConstructor
public enum OptionTypeEnum {

    AB_TEST("abTest", "AB实验") {
        @Override
        public List<OptionVo.Option> getOptions(SelectOptionParam param) {
            List<String> bucket = ActivityService.querySlotList(param.getValue());
            if (CollectionUtils.isEmpty(bucket)) {
                return null;
            }
            return bucket.stream().map(item -> OptionVo.Option.builder().label(item).value(item).build()).collect(Collectors.toList());
        }
    },

    STATIC("static", "静态字段") {
        @Override
        public List<OptionVo.Option> getOptions(SelectOptionParam param) {
            return StaticParamStrategyConfig.getStaticParamStrategy(param.getValue()).getOptions();
        }
    },

    REPLACE("replace", "替换策略") {
        @Override
        public List<OptionVo.Option> getOptions(SelectOptionParam param) {
            String code = param.getResourceCode();
            String strategy = param.getValue();
            List<String> fieldValues = ReplaceStrategyOptionConfig.getFieldsByCodeAndStrategy("newOption_" + code, strategy);
            if (CollectionUtils.isEmpty(fieldValues)) {
                log.error("get_options_field_values_empty, code={}, strategy={}", code, strategy);
                return null;
            }
            Schema schema = ResourceModuleConfig.findSchema(param.getStaticContentType());
            if (schema == null) {
                log.error("get_options_field_schema_null, code={}, strategy={}", code, strategy);
                return null;
            }
            Map<String, String> NamelabelMap = schema.getFields().stream().collect(Collectors.toMap(Schema.Field::getName, Schema.Field::getLabel));
            return fieldValues.stream().map(value -> OptionVo.Option.builder().label(NamelabelMap.get(value)).value(value).build()).collect(Collectors.toList());
        }
    };

    private final String code;

    private final String desc;

    public abstract List<OptionVo.Option> getOptions(SelectOptionParam param);

    /**
     * 根据code获取枚举
     *
     * @param code code
     * @return 枚举
     */
    public static OptionTypeEnum getEnumByCode(String code) {
        return Arrays.stream(OptionTypeEnum.values()).filter(item -> item.getCode().equals(code)).findFirst().orElse(null);
    }
}
