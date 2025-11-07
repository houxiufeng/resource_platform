package com.qunar.marketing.resource.platform.position.engine.vo;

import com.google.common.collect.ImmutableMap;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
public class StrategyContext implements Serializable {

    private String ruleName;

    private String traceId;

}
