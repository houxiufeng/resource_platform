package com.qunar.marketing.resource.platform.common.model;

import com.qunar.marketing.resource.platform.common.enums.UserHistoryActionTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;


/**
 * @Author huihui.yan
 * @Date 2024/2/29
 * @Description
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserHistoryRequest {
    /**
     * 用户设备id
     */
    private String uid;

    /**
     * 设备版本vid
     */
    private String vid;

    /**
     * 设备gid
     */
    private String gid;

    /**
     * 用户名
     */
    private String userName;

    /**
     * 用户行为类型, key为行为类型，value为查询天数
     */
    private Map<UserHistoryActionTypeEnum, Long> userHistoryActionTypeMap;
}
