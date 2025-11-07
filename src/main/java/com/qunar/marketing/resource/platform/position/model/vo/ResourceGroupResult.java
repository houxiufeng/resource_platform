package com.qunar.marketing.resource.platform.position.model.vo;

import com.qunar.marketing.resource.platform.api.model.BaseDataVO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author yunhe.wei
 */
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class ResourceGroupResult<T extends ContentCommonConfigVo> extends BaseDataVO {

    /**
     * 资源位组结果
     */
    private List<ResourceResult<T>> resources;
    /**
     * 资源位组背景图
     */
    private String groupBackUpImage;
}
