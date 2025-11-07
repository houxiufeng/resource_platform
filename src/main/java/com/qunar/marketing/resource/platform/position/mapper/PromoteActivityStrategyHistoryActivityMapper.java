package com.qunar.marketing.resource.platform.position.mapper;

import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

/**
 * 资源位管理中心dao
 *
 * @author 宫政
 * @date 2023/11/17 14:02
 */
@Repository
public interface PromoteActivityStrategyHistoryActivityMapper extends Mapper<PromoteActivityStrategyHistoryDomain> {

    @Delete("delete from tb_promote_activity_strategy_history where activity_code = #{activityCode} and  activity_version=#{activityVersion}")
    Long deleteByActivityIdAndVersion(@Param("activityCode") String activityCode, @Param("activityVersion") Integer activityVersion);

}
