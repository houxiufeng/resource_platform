package com.qunar.marketing.resource.platform.position;

import com.qunar.marketing.resource.platform.position.engine.vo.AppletRequestContext;
import com.qunar.marketing.resource.platform.position.engine.vo.ApplicationRequestContext;
import com.qunar.marketing.resource.platform.position.engine.vo.PublicRequestContext;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

/**
 * @author yunhe.wei
 */
@Mapper
public interface PositionMapStruct {
    PositionMapStruct INSTANT = Mappers.getMapper(PositionMapStruct.class);

    UserRequestContext convertUserRequestContext(PublicRequestContext publicRequestContext);
    UserRequestContext convertUserRequestContext(AppletRequestContext publicRequestContext);
    UserRequestContext convertUserRequestContext(ApplicationRequestContext publicRequestContext);
}
