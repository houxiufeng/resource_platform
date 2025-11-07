package com.qunar.marketing.resource.platform.common.model;

import lombok.Data;

import java.util.Map;

/**
 * Apollo分组返回值
 * @author xiaokai.lin
 * @date 2025/1/2 12:36
 */
@Data
public class ApolloGroupResp {

    private boolean success;

    private Integer status;

    private String msg;

    private Map<String, GroupValue> groupNameAndValueMap;

    @Data
    public static class GroupValue {

        private String groupValue;
    }
}
