package com.qunar.marketing.resource.platform.position.engine.vo;

import lombok.Data;

import java.util.List;

/**
 * @Author zichengc.li
 * @Date 2024/3/27 20:50
 * @Description
 */
@Data
public class ReplaceOptionLoadRequest {

    private String activityCode;
    private List<String> replaceFields;

}
