package com.qunar.marketing.resource.platform.position.model.vo;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MaterialDashBoardDropDownBoxVo {
    private List<ResourceBox> resourceBoxes;
    private Map<String,List<ActivityBox>> activityBoxes;
    private List<BizLineBox> businessLineBoxes;
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BizLineBox{
        @JsonProperty("value")
        private String bizLineCode;
        @JsonProperty("label")
        private String bizLineName;
    }
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ResourceBox{
        @JsonProperty("value")
        private String resourceCode;
        @JsonProperty("label")
        private String resourceName;
    }
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ActivityBox {
        @JsonProperty("value")
        private String activityCode;
        @JsonProperty("label")
        private String activityName;
    }
}

