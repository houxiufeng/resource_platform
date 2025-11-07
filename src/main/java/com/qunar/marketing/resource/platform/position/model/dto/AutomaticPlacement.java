package com.qunar.marketing.resource.platform.position.model.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * @author yunhe.wei
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class AutomaticPlacement extends ActivityUpdateDto{
    /**
     * 白名单验证用户
     */
    List<String> whiteListUser;
    /**
     * 创建用户
     */
    String userId;

}
