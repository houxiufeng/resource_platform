package com.qunar.marketing.resource.platform.position.model.dto;

import com.qunar.marketing.resource.platform.position.model.doc.MaterialDashboardDoc;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MaterialDashboardEsDto {
    private String uniqueKey ;
    /**
     * 策略组id
     */
    private Long strategyId;
    private String resourceName;
    private String resourceCode;
    private String activityName;
    private String activityCode;
    /**
     * 活动版本号
     */
    private Integer version;
    private String belongBiz;
    private String identity;
    /**
     * 实验号-实验桶
     */
    private List<MaterialDashboardDoc.ExpIdAndBucket> expIdAndBucketsList;
    /**
     * tagger code-匹配值
     */
    private List<MaterialDashboardDoc.TagCodeAndMatch> tagCodeAndMatchesList;
    /**
     * 曝光pv
     */
    private Long exposurePV;
    /**
     * 曝光uv
     */
    private Long exposureUV;

    /**
     * 时间
     */
    private String updateTime;
    /**
     * 图片预览
     */
    private List<MaterialDashboardDoc.ImagePreview> imagePreviewList;
    /**
     * 去修改 Url
     */
    private String toUpdateUrl;
    /**
     * 版本记录Url
     */
    private String versionRecordUrl;
}
