package com.qunar.marketing.resource.platform.position.mapper;

import com.qunar.marketing.resource.platform.position.domain.ActivityMaterialDomain;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

import java.util.Set;

/**
 * 资源位管理中心dao
 *
 * @author xiaokai.lin
 * @date 2023/11/17 14:02
 */
@Repository
public interface ActivityMaterialMapper extends Mapper<ActivityMaterialDomain> {

    Long deleteByIds(@Param("ids")Set<Long> ids);
}
