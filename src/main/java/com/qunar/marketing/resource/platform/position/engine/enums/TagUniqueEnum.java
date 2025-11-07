package com.qunar.marketing.resource.platform.position.engine.enums;

import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * 用户信息枚举
 * @author xiaokai.lin
 * @date 2024/1/22 17:00
 */
@Getter
@AllArgsConstructor
public enum TagUniqueEnum {

    USERNAME("username", "用户名") {
        @Override
        public String getTagUnique(UserRequestContext userRequestContext) {
            return userRequestContext.getUserName();
        }
    },

    USER_ID("userid", "用户id") {
        @Override
        public String getTagUnique(UserRequestContext userRequestContext) {
            return userRequestContext.getUserId();
        }
    };

    private final String code;

    private final String desc;

    public static TagUniqueEnum getByCode(String code) {
        return Arrays.stream(TagUniqueEnum.values()).filter(tagUniqueEnum ->
                tagUniqueEnum.getCode().equals(code)).findFirst().orElse(null);
    }

    public abstract String getTagUnique(UserRequestContext userRequestContext);
}
