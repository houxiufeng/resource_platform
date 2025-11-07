package com.qunar.marketing.resource.platform.position.model.dto;

import com.qunar.fd.qdoc.core.annotation.QParamModelProperty;
import lombok.Data;
import org.hibernate.validator.constraints.NotBlank;

import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

/**
 * 新增资源位dto
 *
 * @author xiaokai.lin
 * @date 2023/11/22 14:15
 */
@Data
public class ResourceInsertDto extends ResourceUpdateDto {
    /**
     * 资源位名称
     */
    @NotBlank(message="资源位名称不能为空")
    @Size(max = 20, message = "资源位名称长度不能超过20个字符")
    @Pattern(regexp = "^[a-zA-Z\\u4e00-\\u9fa5]+$", message = "资源位名称只支持大小写字母、中文")
    @QParamModelProperty(name = "name", value = "资源位名称")
    private String name;

    /**
     * 资源位code
     */
    @NotBlank(message="资源位code不能为空")
    @Size(max = 35, message = "资源位code长度不能超过35个字符")
    @Pattern(regexp = "^[a-zA-Z_\\-]+$", message = "资源位code只支持大小写字母、_、-")
    @QParamModelProperty(name = "code", value = "资源位code")
    private String code;

    @NotBlank(message="业务线不能为空")
    @QParamModelProperty(name = "biz", value = "业务线")
    private String biz;

    @QParamModelProperty(name = "creator", value = "创建人")
    private String creator;
}
