package com.qunar.marketing.resource.platform.common.model;

import lombok.Data;

@Data
public class FinancialRealNameResponse {

    private boolean ret;

    private String errcode;

    private String errmsg;

    private String version;

    private RealNameVo data;

    public boolean hasError() {
        return !this.ret;
    }
}