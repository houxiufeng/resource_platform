package com.qunar.marketing.resource.platform.position.enums;

import com.qunar.flight.qmonitor.QMonitor;
import lombok.Getter;

/**
 * @author yunhe.wei
 */

@Getter
public enum ActivityMngSceneTypeEnum {
    NEW_CRETE("NEW_CRETE", "新建"), //新增一个活动
    DRAFT_SAVE("DRAFT_SAVE", "草稿暂存"), //基于已有的一个活动进行新增
    SUBMIT("SUBMIT", "提交"), //
    UPGRADE("UPGRADE", "升级"), //升级暂存; 要创建一个新的活动版本

    ;


    private String code;
    private String desc;

    ActivityMngSceneTypeEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;

    }

    public static ActivityMngSceneTypeEnum getEnumByCode(String code) {
        for (ActivityMngSceneTypeEnum typeEnum : ActivityMngSceneTypeEnum.values()) {
            if (typeEnum.getCode().equals(code)) {
                return typeEnum;
            }
        }
        QMonitor.recordOne("get_activity_mng_scene_enum_error");
        return null;
    }

    public String getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }
}
