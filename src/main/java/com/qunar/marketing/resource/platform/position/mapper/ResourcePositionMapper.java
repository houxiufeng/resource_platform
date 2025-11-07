package com.qunar.marketing.resource.platform.position.mapper;

import com.qunar.marketing.resource.platform.position.domain.ResourcePositionDomain;
import com.qunar.marketing.resource.platform.position.model.dto.ResourcePageDto;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Result;
import org.apache.ibatis.annotations.Results;
import org.apache.ibatis.annotations.Select;
import org.springframework.stereotype.Repository;
import tk.mybatis.mapper.common.Mapper;

import java.util.List;

/**
 * 资源位管理dao
 *
 * @author xiaokai.lin
 * @date 2023/11/17 14:02
 */
@Repository
public interface ResourcePositionMapper extends Mapper<ResourcePositionDomain> {

    /**
     * 查询全部资源位code（含资源位组）
     *
     * @return 资源位code列表
     */
    @Select("select id,code,name from tb_resource_position where status != -1")
    List<ResourcePositionDomain> selectAllCodeConGroup();

    /**
     * 查询全部资源位code（不含资源位组）
     *
     * @return 资源位code列表
     */
    @Select("select id,code,name from tb_resource_position where is_group = 0 and status != -1")
    List<ResourcePositionDomain> selectAllCode();

    @Select("select * from tb_resource_position where code = #{resourceCode} and status != -1")
    @Results({
            @Result(column = "responsible_person", property = "responsiblePerson"),
            @Result(column = "is_group", property = "isGroup"),
            @Result(column = "group_back_image", property = "groupBackImage"),
            @Result(column = "group_resource_codes", property = "groupResourceCodes"),
            @Result(column = "need_backup_resource", property = "needBackupResource"),
            @Result(column = "backup_content_type", property = "backupContentType"),
            @Result(column = "backup_config_content", property = "backupConfigContent"),
            @Result(column = "pv_count", property = "pvCount"),
            @Result(column = "last_modifier", property = "lastModifier"),
            @Result(column = "create_time", property = "createTime"),
            @Result(column = "update_time", property = "updateTime"),
    })
    ResourcePositionDomain selectByCode(@Param("resourceCode") String resourceCode);

    List<ResourcePositionDomain> selectByActiveCode(@Param("dto") ResourcePageDto dto);

}
