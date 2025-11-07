package com.qunar.marketing.resource.platform.position.mapper;

import com.qunar.marketing.resource.platform.position.domain.ResourceWhiteUserDomain;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

/**
 * 资源位白名单dao
 * @author xiaokai.lin
 * @date 2024/3/7 15:05
 */
@Repository
public interface ResourceWhiteUserMapper extends Mapper<ResourceWhiteUserDomain> {
}
