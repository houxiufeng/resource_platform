package com.qunar.marketing.resource.platform.position.model.vo;

import com.qunar.marketing.resource.platform.api.model.BaseDataVO;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * APP首页弹窗
 * @author xiaokai.lin
 * @date 2024/11/13 17:44
 */
@Data
@Builder
@EqualsAndHashCode(callSuper = true)
public class AppHomePagePopupVo extends BaseDataVO {

    /**
     * 弹窗类型
     */
    private Integer homePopType;

    /**
     * 活动id，埋点使用
     */
    private String bizName;

    /**
     * 图片url
     */
    private String imgURL;

    /**
     * 活动跳转链接/hy页面跳转链接
     */
    private String jumpURL;

    /**
     * lottie链接
     */
    private String lottieURL;

    /**
     * 动态数据，例如券信息
     */
    private Object hyPopupData;

    /**
     * 扩张字段
     */
    private String ext;

    /**
     * 是否循环播放， popType=4 会用到
     */
    private Boolean loopPlay;
}
