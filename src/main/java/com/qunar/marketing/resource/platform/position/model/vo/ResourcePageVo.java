package com.qunar.marketing.resource.platform.position.model.vo;

import com.qunar.fd.qdoc.core.annotation.QParamModelProperty;
import com.qunar.marketing.resource.platform.position.model.dto.ResourceDetailResponse;
import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 资源位列表页vo
 * @author xiaokai.lin
 * @date 2023/11/20 14:58
 */
@Data
@Builder
public class ResourcePageVo {

    /**
     * 数据总量
     */
    @QParamModelProperty(name = "totalNum", value = "数据总量")
    private Long totalNum;

    /**
     * 分页列表
     */
    @QParamModelProperty(name = "pageList", value = "分页列表")
    private List<ResourceDetailResponse> pageList;
}
