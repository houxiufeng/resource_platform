package com.qunar.marketing.resource.platform.position.model;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
@NoArgsConstructor
public class FrontModuleVo {
    private List<FrontOptionData> displayTypeList;

    private List<FrontOptionData> contentTypeList;

    private JSONObject sourceContentType;
}
