package com.qunar.marketing.resource.platform.position.render;

import com.qunar.marketing.resource.platform.position.enums.ResourceTypeEnum;
import com.qunar.marketing.resource.platform.position.model.vo.ContentCommonConfigVo;
import org.springframework.stereotype.Component;

@Component
public class CustomFieldRender extends AbstractStaticContentRender<ContentCommonConfigVo> {


    @Override
    public String getTypeCode() {
        return ResourceTypeEnum.CUSTOM_FIELD.getCode();
    }

}
