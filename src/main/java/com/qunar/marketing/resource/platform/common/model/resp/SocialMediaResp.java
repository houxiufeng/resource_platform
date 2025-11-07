package com.qunar.marketing.resource.platform.common.model.resp;

import lombok.Data;

/**
 * 公共社群身份返回值
 * @author xiaokai.lin
 * @date 2024/11/25 13:58
 */
@Data
public class SocialMediaResp {

    /**
     * 状态码
     */
    private Integer code;

    /**
     * 异常提示
     */
    private String msg;

    /**
     * 身份数据
     */
    private IdentityData data;

    @Data
    public static class IdentityData {

        /**
         * 身份
         */
        private String identity;

        /**
         * 调整链接
         */
        private String jumpUrl;
    }
}
