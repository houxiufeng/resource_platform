package com.qunar.marketing.resource.platform.position.model.dto;

import com.qunar.fd.qdoc.core.annotation.QParamModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.validator.constraints.NotBlank;
import org.hibernate.validator.constraints.NotEmpty;

import javax.validation.constraints.Future;
import javax.validation.constraints.NotNull;
import java.util.Date;
import java.util.List;

@Data
@NoArgsConstructor
public class ActivityCreateDto {

    @QParamModelProperty(name = "name", value = "活动名称")
    @NotBlank(message = "活动名称不能为空")
    private String name;

    @QParamModelProperty(name = "code", value = "活动编码")
    private String code;

    @QParamModelProperty(name = "priority", value = "优先级")
    private Integer priority;

    @NotEmpty(message = "活动负责人不能为空")
    @NotNull(message = "活动负责人不能为空")
    @QParamModelProperty(name = "responsiblePerson", value = "活动负责人")
    private List<String> responsiblePerson;

    @NotBlank(message = "资源位编码不能为空")
    @QParamModelProperty(name = "resourceCode", value = "资源位编码")
    private String resourceCode;

    private Integer preVersion;

    @NotNull(message = "开始时间不能为空")
    @QParamModelProperty(name = "startTime", value = "开始时间")
    private Date startTime;

    @Future(message = "日期必须是未来的日期")
    @NotNull(message = "结束时间不能为空")
    @QParamModelProperty(name = "endTime", value = "结束时间")
    private Date endTime;

    @QParamModelProperty(name = "defaultFlag", value = "是否兜底活动 0:非兜底 1：兜底")
    private int defaultFlag;

    /**
     * 1 自动化创建 0 手动创建
     */
    private int automatic;
}
