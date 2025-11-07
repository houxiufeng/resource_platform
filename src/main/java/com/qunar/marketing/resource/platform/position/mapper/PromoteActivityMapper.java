package com.qunar.marketing.resource.platform.position.mapper;

import com.qunar.marketing.resource.platform.position.domain.PromoteActivityDomain;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

/**
 * 资源位管理中心dao
 *
 * @author xiaokai.lin
 * @date 2023/11/17 14:02
 */
@Repository
public interface PromoteActivityMapper extends Mapper<PromoteActivityDomain> {

    @Select("select * from tb_promote_activity where resource_code = #{resourceCode}")
    List<PromoteActivityDomain> selectActivityList(@Param("resourceCode") String resourceCode);

    @Select("select count(1) from tb_promote_activity where resource_code = #{resourceCode}")
    Long selectCodeCount(@Param("resourceCode") String resourceCode);

}
