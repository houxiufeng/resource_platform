package com.qunar.marketing.resource.platform.common.model;

import lombok.Data;

import java.util.Map;

/**
 * @author yunhe.wei
 * {
 *     "formKey":"m5c1cc5868b629c1efa1d57ab983f6c4a",//流程key,必填项
 *     "currentUserId":"xing.zhou",//发起人qtalk,必填项
 *     "version":"1",//版本号,必填项
 *     "appCode":"newoa",//appCode,必填项
 *     "formDatas":{//流程表单数据,必填项
 *         "昵称":"测试",
 *     }
 * }
 */
@Data
public class AuditParam {
    private String formKey;
    private String currentUserId;
    private String version;
    private String appCode;
    private Map<String,String> formDatas;
}
