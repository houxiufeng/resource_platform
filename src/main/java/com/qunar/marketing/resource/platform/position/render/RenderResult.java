package com.qunar.marketing.resource.platform.position.render;

import com.qunar.marketing.resource.platform.api.model.BaseDataVO;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class RenderResult extends BaseDataVO {

    //响应结果,根据是否成功返回
    private Object result;

    private Boolean backUp;


    public RenderResult(Object result) {
        this.result = result;
    }
}
