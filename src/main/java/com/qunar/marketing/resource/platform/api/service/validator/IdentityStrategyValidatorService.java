package com.qunar.marketing.resource.platform.api.service.validator;

import com.qunar.marketing.resource.platform.position.config.IdentityStrategyConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.validate.AbstractQTableValidator;
import qunar.tc.qconfig.client.validate.ValidateQRow;
import qunar.tc.qconfig.client.validate.ValidateQTable;

import java.util.HashMap;
import java.util.Map;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.NUM_ONE;
import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.NUM_ZERO;

/**
 * 身份策略配置校验器
 * @author xiaokai.lin
 * @date 2024/11/26 19:14
 */
@Slf4j
@Service
public class IdentityStrategyValidatorService extends AbstractQTableValidator {

    private static final Map<String, Integer> GIFT_ID_MAP = new HashMap<>();

    @Override
    protected void doValidate(ValidateQTable validateQTable) {
        for (ValidateQRow row : validateQTable.rows()) {
            String identityEnum = row.get("identityEnum").value();
            if (!IdentityStrategyConfig.identityConfigMap.containsKey(identityEnum)) {
                GIFT_ID_MAP.put(identityEnum, NUM_ONE);
            } else if (GIFT_ID_MAP.get(identityEnum) == null || GIFT_ID_MAP.get(identityEnum) == NUM_ZERO) {
                GIFT_ID_MAP.put(identityEnum, NUM_ONE);
            } else {
                row.error("身份枚举不可重复！identityEnum:" + identityEnum);
            }
            String identityCode = row.get("identityCode").value();
            if (!IdentityStrategyConfig.identityEnumMap.containsKey(identityCode)) {
                GIFT_ID_MAP.put(identityCode, NUM_ONE);
            } else if (GIFT_ID_MAP.get(identityCode) == null || GIFT_ID_MAP.get(identityEnum) == NUM_ZERO) {
                GIFT_ID_MAP.put(identityCode, NUM_ONE);
            } else {
                row.error("身份code不可重复！identityCode:" + identityCode);
            }
        }
        GIFT_ID_MAP.clear();
    }
}
