package com.qunar.marketing.resource.platform.position.engine.enums;

public enum ConditionRelEnum {
    AND("AND", "且"), OR("OR", "或"), NOT("NOT", "非"),
    ;
    private String code;

    private String desc;

    ConditionRelEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public String getCode() {
        return code;
    }
}
