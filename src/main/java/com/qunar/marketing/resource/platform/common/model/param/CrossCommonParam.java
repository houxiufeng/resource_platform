package com.qunar.marketing.resource.platform.common.model.param;

import lombok.Data;

/**
 * 交叉券通用参数
 * @author xiaokai.lin
 * @date 2025/1/8 17:02
 */
@Data
public class CrossCommonParam {

    /**
     * 用户名
     */
    private String userName;

    /**
     * 用户id
     */
    private String userId;

    /**
     * 场景值
     */
    private String scene;
}
