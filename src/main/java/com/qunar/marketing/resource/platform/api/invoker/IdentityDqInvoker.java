package com.qunar.marketing.resource.platform.api.invoker;

import com.google.common.collect.Maps;
import com.qunar.market.util.JsonUtils;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.SPLITTER_COMMA;

@Component
@Slf4j
@DependsOn("invokerConfig")
public class IdentityDqInvoker extends BaseDataQueryInvoker<List<String>, Map<String, String>> {

    public static final String IDENTITY_VALUE = "identityValue";
    public static final String USER_NAME = "userName";


    @Override
    public  Map<String, String> buildParamToMap(Map<String, String> param) throws Exception {
        return null;
    }

    @Override
    public String buildParamToJson(Map<String, String> params) throws Exception {
        String userName = params.get(USER_NAME);
        List<String> identityEnums = SPLITTER_COMMA.splitToList(params.get(IDENTITY_VALUE));
        IdentityDto identityDto = IdentityDto.builder().identityEnumList(identityEnums).userName(userName).build();
        return JsonUtils.toJson(identityDto);
    }

    @Override
    public List<String> parseResult(Map<String, String> params, String response) throws Exception {
        IdentityRes identityRes = JsonUtils.fromJson(response, IdentityRes.class);
        if (identityRes == null || identityRes.getStatus() != 0 || CollectionUtils.isEmpty(identityRes.getData())) {
            return null;
        }
        List<IdentityVo> data = identityRes.getData();
        return data.stream().map(s -> {
            if (s.getAuthority() && s.getResult() == 1) {
                return s.getIdentityEnum();
            }
            return null;
        }).filter(Objects::nonNull).collect(Collectors.toList());
    }


    @Override
    public String getCacheKey(Map<String, String> params) {
        String collect = Arrays.stream(params.get(IDENTITY_VALUE).split(",")).sorted().collect(Collectors.joining(","));
        return String.format("%s_%s", params.get(USER_NAME), collect);
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class IdentityDto {
        /**
         * 用户名
         */
        private String userName;
        /**
         * 枚举列表
         */
        private List<String> identityEnumList;
    }

    @Data
    public static class IdentityVo {
        /**
         * 身份枚举
         */
        private String identityEnum;
        /**
         * 是否是该身份  1 是   2 不是   -1 未知
         */
        private Integer result;
        /**
         * 是否是有权限 true有权限，false 没权限
         */
        private Boolean authority;
    }

    @Data
    public static class IdentityRes {

        private Integer status;
        private List<IdentityVo> data;
    }

    public List<String> getIdentity(String userName, String identityValue) {
        if (StringUtils.isAnyBlank(userName, identityValue)) {
            return null;
        }
        Map<String, String> params = Maps.newHashMap();
        params.put(IDENTITY_VALUE, identityValue);
        params.put(USER_NAME, userName);
        return query(params);
    }


}
