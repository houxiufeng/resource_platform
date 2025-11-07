package com.qunar.marketing.resource.platform.position.model.doc;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 素材看板 es索引doc对象
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MaterialDashboardDoc {
    private String uniqueKey;
    /**
     * 策略组id
     */
    private Long strategyId;
    private String uid;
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
    private List<ExpIdAndBucket> expIdAndBucketsList;
    /**
     * tagger code-匹配值
     */
    private List<TagCodeAndMatch> tagCodeAndMatchesList;
    /**
     * 策略更新时间
     */
    private String updateTime;
    /**
     * 文档插入时间
     */
    private String insertTime;
    /**
     * 图片预览
     */
    private List<ImagePreview> imagePreviewList;
    private String ext;
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ImagePreview {
        private String imageUrl;
        private String subTitle;
    }
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ExpIdAndBucket {
        private String expId;
        private String buckets;
    }
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TagCodeAndMatch {
        private String tagCode;
        private String tagMatch;
    }
}
