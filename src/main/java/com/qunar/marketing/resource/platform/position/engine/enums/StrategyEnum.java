package com.qunar.marketing.resource.platform.position.engine.enums;

public enum StrategyEnum  {
    ;

    private String uniqueCode;

    private String name;

    private String desc;

    StrategyEnum(String uniqueCode, String name, String desc) {
        this.uniqueCode = uniqueCode;
        this.name = name;
        this.desc = desc;
    }
}
