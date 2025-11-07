package com.qunar.marketing.resource.platform.position.enums;

/**
 * 活动变更类型
 * */
public enum ActivityChangeTypeEnum {
    APPROVING("APPROVING","审批中"),
    SUCCESS("ONLINE","上线"),
    ONLINE("ONLINE","上线"),
    OFFLINE("OFFLINE","下线"),
    GRAY("GRAY","灰度中");

    private String code;
    private String desc;

    ActivityChangeTypeEnum(String code,String desc){
        this.code=code;
        this.desc=desc;
    }

    public String getCode() {
        return code;
    }

    public static ActivityChangeTypeEnum getEnumByCode(String code) {
        for (ActivityChangeTypeEnum typeEnum : ActivityChangeTypeEnum.values()) {
            if (typeEnum.getCode().equals(code)) {
                return typeEnum;
            }
        }
        //TODO 抛出异常
        return null;
    }

}
