package com.qunar.marketing.resource.platform.common.model;

import lombok.Data;

/**
 * @author xiaokai.lin
 * @date 2024/1/22 15:58
 */
@Data
public class TagInfoResp {

    private Integer status;

    private String message;

    private TagData data;

    @Data
    public static class TagData {

        /**
         * 条件主键
         */
        private String tagUnique;
    }
}
