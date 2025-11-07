package com.qunar.marketing.resource.platform.manager.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @Author huihui.yan
 * @Date 2025/1/8
 * @Description
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ClientVersionQueryRequest {

    private String pid;

    private String platform;

}
