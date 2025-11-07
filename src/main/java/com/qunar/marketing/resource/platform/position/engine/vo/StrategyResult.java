package com.qunar.marketing.resource.platform.position.engine.vo;

import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@Data
public class StrategyResult<T> {

    /**
     * 是否check通过 true:通过 false:不通过
     * */
    private Boolean execSuccess;

    /**
     * 执行失败原因
     * */
    private String failReason;
    /**
     * 执行结果
     * */
    private T result;

}
