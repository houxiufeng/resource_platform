package com.qunar.marketing.resource.platform.position.model.param;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.validator.constraints.NotBlank;

import javax.validation.constraints.NotNull;
import java.util.Date;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MaterialDashBoardExposureParam {
    @NotNull(message = "策略组ID不能为空")
    private Long strategyId;
    @NotNull(message = "活动版本不能为空")
    private Integer version;
    @NotNull(message = "开始时间不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;
    @NotNull(message = "结束不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;
    /**
     * 获取曝光数据的类型 分 pv / uv
     */
    @NotBlank(message = "曝光类型不能为空")
    private String type;
}
