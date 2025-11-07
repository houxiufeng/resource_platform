package com.qunar.marketing.resource.platform.position.model.dto;

import com.qunar.marketing.resource.platform.common.model.Cparam;
import lombok.Builder;
import lombok.Data;

/**
 * @author yunhe.wei
 */
@Data
@Builder
public class ReplaceFiledDto {
    String resourceCode;
    String userName;
    Cparam cparam;
    UserIntentionResponse.UserIntention userIntention;




}
