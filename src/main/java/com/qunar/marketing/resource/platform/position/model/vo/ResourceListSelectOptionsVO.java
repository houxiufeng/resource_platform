package com.qunar.marketing.resource.platform.position.model.vo;

import lombok.Data;

import java.util.List;

/**
 * @Author huihui.yan
 * @Date 2025/1/8
 * @Description
 */
@Data
public class ResourceListSelectOptionsVO {

    private List<OptionsVO> bizList;

    private List<OptionsVO> resourceCodeList;

    private List<OptionsVO> resourceNameList;

    private List<OptionsVO> activityCodeList;

    private List<OptionsVO> activityUpdaterList;


    public static class OptionsVO {
        private String key;

        private String value;

    }
}


