package com.qunar.marketing.resource.platform.position.model.dto;

import com.qunar.fd.qdoc.core.annotation.QParamModelProperty;
import lombok.Data;

/**
 * 资源位分页dto
 *
 * @author xiaokai.lin
 * @date 2023/11/22 20:28
 */
@Data
public class ResourcePageDto {

    /**
     * 资源位code
     */
    @QParamModelProperty(name = "code", value = "资源位code")
    private String code;

    /**
     * 资源位名称
     */
    @QParamModelProperty(name = "name", value = "资源位名称")
    private String name;

    /**
     * 页码
     */
    @QParamModelProperty(name = "pageNum", value = "页码")
    private Integer pageNum;

    /**
     * 分页大小
     */
    @QParamModelProperty(name = "pageSize", value = "分页大小")
    private Integer pageSize;

    /**
     * 活动code
     */
    @QParamModelProperty(name = "activityCode", value = "活动code")
    private String activityCode;

    /**
     * 所属业务线
     */
    @QParamModelProperty(name = "biz", value = "业务线")
    private String biz;

    /**
     * 负责人
     */
    @QParamModelProperty(name = "responsiblePerson", value = "负责人")
    private String responsiblePerson;

    /**
     * 修改人
     */
    @QParamModelProperty(name = "lastModifier", value = "修改人")
    private String lastModifier;

    /**
     * 是否只看自己负责资源位
     */
    @QParamModelProperty(name = "selfFlag", value = "是否只看自己负责资源位")
    private boolean selfFlag;


    private String userName;

}

