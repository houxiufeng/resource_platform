package com.qunar.marketing.resource.platform.position.enums;

import com.qunar.marketing.resource.platform.position.model.dto.ResourceUpdateDto;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * @author xiaokai.lin
 * @date 2024/2/29 20:33
 */
@Getter
@AllArgsConstructor
public enum ResourcePopEnum {

    ORDINARY_RESOURCE("ordinary", "普通资源位") {
        @Override
        public boolean checkParam(ResourceUpdateDto dto) {
            return true;
        }
    },

    POP_RESOURCE("pop", "弹窗资源位") {
        @Override
        public boolean checkParam(ResourceUpdateDto dto) {
            return dto.getPvCount() != null && dto.getDay() != null && dto.getCount() != null;
        }
    };

    private final String code;

    private final String desc;

    public static ResourcePopEnum getEnumByCode(String code) {
        return Arrays.stream(ResourcePopEnum.values()).filter(resourceTypeEnum ->
                resourceTypeEnum.getCode().equals(code)).findFirst().orElse(null);
    }

    public abstract boolean checkParam(ResourceUpdateDto dto);
}
