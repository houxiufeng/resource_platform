package com.qunar.marketing.resource.platform.position.mapper;

import com.qunar.marketing.resource.platform.position.domain.PromoteActivityHistoryDomain;
import org.apache.ibatis.annotations.*;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

import java.util.Date;
import java.util.List;

/**
 * 资源位管理中心dao
 *
 * @author xiaokai.lin
 * @date 2023/11/17 14:02
 */
@Repository
public interface PromoteActivityHistoryActivityMapper extends Mapper<PromoteActivityHistoryDomain> {

    @Select("select count(1) from tb_promote_activity_history where code = #{code}")
    Long countOfCode(@Param("code") String code);

    @Select("select max(version) from tb_promote_activity_history where code = #{code}")
    Integer maxVersion(@Param("code") String code);

    @Select("select * from tb_promote_activity_history where code = #{code} and status != 'deleted' " +
            "ORDER BY CASE WHEN status != 'offline' THEN 0 ELSE 2 END, version DESC")
    @Results({
            @Result(column = "resource_code", property = "resourceCode"),
            @Result(column = "white_list", property = "whiteList"),
            @Result(column = "white_list_config", property = "whiteListConfig"),
            @Result(column = "gray_rate", property = "grayRate"),
            @Result(column = "start_time", property = "startTime"),
            @Result(column = "end_time", property = "endTime"),
            @Result(column = "create_time", property = "createTime"),
            @Result(column = "update_time", property = "updateTime"),
            @Result(column = "last_modifier", property = "lastModifier"),
            @Result(column = "process_id", property = "processId"),
            @Result(column = "responsible_person", property = "responsiblePerson"),
            @Result(column = "pre_version", property = "preVersion"),
    })
    List<PromoteActivityHistoryDomain> queryOrder(@Param("code") String code);

    @Select("select * from tb_promote_activity_history where code = #{code} ORDER BY update_time DESC LIMIT #{limit}")
    @Results({
            @Result(column = "resource_code", property = "resourceCode"),
            @Result(column = "white_list", property = "whiteList"),
            @Result(column = "white_list_config", property = "whiteListConfig"),
            @Result(column = "gray_rate", property = "grayRate"),
            @Result(column = "start_time", property = "startTime"),
            @Result(column = "end_time", property = "endTime"),
            @Result(column = "create_time", property = "createTime"),
            @Result(column = "update_time", property = "updateTime"),
            @Result(column = "last_modifier", property = "lastModifier"),
            @Result(column = "process_id", property = "processId"),
            @Result(column = "responsible_person", property = "responsiblePerson"),
            @Result(column = "pre_version", property = "preVersion"),
    })
    List<PromoteActivityHistoryDomain> queryRecentActivity(@Param("code") String code, @Param("limit") Integer limit);

    @Update("update tb_promote_activity_history set priority = #{priority} where code = #{code}")
    Integer updateActivityHistoryPriority(@Param("priority") Integer priority, @Param("code") String code);

    @Select("select version from tb_promote_activity_history where code = #{code} ORDER BY update_time DESC LIMIT #{limit}")
    List<Integer> queryRecentVersion(@Param("code") String code, @Param("limit") Integer limit);

    @Update("update tb_promote_activity_history set start_time = #{startTime}, end_time = #{endTime} where code = #{code}")
    Integer updateActivityPeriod(@Param("code") String code, @Param("startTime") Date startTime, @Param("endTime") Date endTime);

    @Results({
            @Result(column = "resource_code", property = "resourceCode"),
            @Result(column = "white_list", property = "whiteList"),
            @Result(column = "white_list_config", property = "whiteListConfig"),
            @Result(column = "gray_rate", property = "grayRate"),
            @Result(column = "start_time", property = "startTime"),
            @Result(column = "end_time", property = "endTime"),
            @Result(column = "create_time", property = "createTime"),
            @Result(column = "update_time", property = "updateTime"),
            @Result(column = "last_modifier", property = "lastModifier"),
            @Result(column = "process_id", property = "processId"),
            @Result(column = "responsible_person", property = "responsiblePerson"),
            @Result(column = "pre_version", property = "preVersion"),
    })
    @Select("select * from tb_promote_activity_history where code = #{code} ORDER BY update_time DESC LIMIT 1")
    PromoteActivityHistoryDomain queryMaxVersionActivityHistory(@Param("code") String code);
}
