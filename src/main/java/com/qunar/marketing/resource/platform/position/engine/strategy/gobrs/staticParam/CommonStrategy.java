package com.qunar.marketing.resource.platform.position.engine.strategy.gobrs.staticParam;

import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.model.BParam;
import com.qunar.marketing.resource.platform.common.model.Cparam;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Optional;
import java.util.stream.Stream;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.BPARAM;
import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.CPARAM;

@Slf4j
@Service
public class CommonStrategy implements StaticStrategy{
    @Override
    public boolean checkParam(UserRequestContext userRequestContext, String staticFieldName, String staticVal) {
        if (StringUtils.isBlank(staticFieldName)) {
            return false;
        }
        Object fieldValue;
        try {
            if (staticFieldName.startsWith(CPARAM + ".")) {
                fieldValue = getFieldValue(JsonUtils.fromJson(userRequestContext.getCParam(), Cparam.class), getFieldName(staticFieldName));
            } else if (staticFieldName.startsWith(BPARAM + ".")) {
                fieldValue = getFieldValue(JsonUtils.fromJson(userRequestContext.getBParam(), BParam.class), getFieldName(staticFieldName));
            } else {
                fieldValue = getFieldValue(userRequestContext, staticFieldName);
            }
            log.info("checkParam fieldValue:{}, staticVal:{}", fieldValue, staticVal);
            if (fieldValue == null) {
                return false;
            }
            String fieldValueStr = fieldValue.toString();
            //支持前缀匹配，例如:staticVal=abc*,ios. 那么fieldValueStr=abcxxx 或者 abc 都满足条件
            return  Optional.ofNullable(staticVal)
                    .map(x -> x.split(","))
                    .map(Arrays::stream)
                    .orElseGet(() -> Stream.of())
                    .map(String::trim)
                    .anyMatch(x -> {
                        if (x.endsWith("*")) {
                            return fieldValueStr.startsWith(x.substring(0, x.length() - 1));
                        }
                        return x.equalsIgnoreCase(fieldValueStr);
                    });
        } catch (Exception e) {
            log.error("CommonStrategy获取字段值失败", e.getMessage());
            return false;
        }
    }

    private String getFieldName(String staticKey) {
        if (staticKey.startsWith(CPARAM + ".")) {
            return staticKey.substring(CPARAM.length() + 1);
        } else if (staticKey.startsWith(BPARAM + ".")) {
            return staticKey.substring(BPARAM.length() + 1);
        } else {
            return staticKey;
        }
    }

    private Object getFieldValue(Object targetObject, String fieldName) throws NoSuchFieldException, IllegalAccessException {
        if (targetObject == null) {
            return null;
        }
        Field field = targetObject.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        return field.get(targetObject);
    }
}
