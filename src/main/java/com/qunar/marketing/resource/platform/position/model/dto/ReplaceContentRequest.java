package com.qunar.marketing.resource.platform.position.model.dto;

import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.enums.ReplaceContentEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * @Author zichengc.li
 * @Date 2024/3/27 13:04
 * @Description
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReplaceContentRequest {

    private String activityCode;

    private List<String> orderList;

    private List<String> fieldList;

    private UserRequestContext userRequestContext;

    private Map<String, String> strategyResultMap;

    private Map<ReplaceContentEnum, String> replaceContentMap;

    private PositionStrategyContext.ResultInfo resultInfo;

    private String interfaceCallResult;
}
