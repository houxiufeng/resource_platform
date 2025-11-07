package com.qunar.marketing.resource.platform.position.model.param;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.validator.constraints.NotBlank;

import java.util.Date;
import java.util.List;
import javax.validation.constraints.NotNull;
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MaterialDashBoardListParam {
    @NotBlank(message = "资源位名称不能为空")
    private String resourceCode;
    @NotBlank(message = "活动名称不能为空")
    private String activityCode;
    private String belongBiz;
    private String expId;
    private String bucket;
    private String tagCode;
    private String tagMatch;
    @NotNull(message = "开始时间不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;
    @NotNull(message = "结束时间不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;
    private String subTitle;
    /**
     * 分页
     */
    private Integer pageNum;
    private Integer pageSize;

}
