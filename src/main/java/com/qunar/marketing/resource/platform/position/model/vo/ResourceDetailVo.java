package com.qunar.marketing.resource.platform.position.model.vo;

import com.qunar.fd.qdoc.core.annotation.QParamModelProperty;
import com.qunar.marketing.resource.platform.position.model.dto.ResourceInsertDto;
import lombok.Data;

import java.util.Date;
import java.util.Map;

/**
 * 资源位详情页vo
 * @author xiaokai.lin
 * @date 2023/11/20 14:50
 */
@Data
public class ResourceDetailVo extends ResourceInsertDto {

    /**
     * 已上线活动（列表页用）
     */
    @QParamModelProperty(name = "onlineActivityMap", value = "已上线活动，活动code：版本号")
    private Map<String, String> onlineActivityMap;

    /**
     * OA流水号（列表页用）
     */
    @QParamModelProperty(name = "processId", value = "OA流水号")
    private String processId;

    /**
     * 资源位状态，见枚举PositionStatusEnum
     */
    @QParamModelProperty(name = "status", value = "资源位状态")
    private Integer status;

    /**
     * 创建时间（列表页用）
     */
    @QParamModelProperty(name = "createTime", value = "创建时间")
    private Date createTime;
}
