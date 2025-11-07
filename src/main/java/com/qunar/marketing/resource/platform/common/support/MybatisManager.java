package com.qunar.marketing.resource.platform.common.support;

import com.qunar.marketing.resource.platform.position.domain.*;
import com.qunar.marketing.resource.platform.position.mapper.*;
import com.qunar.marketing.resource.platform.position.model.dto.ResourcePageDto;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import tk.mybatis.mapper.entity.Example;

import java.util.Date;
import java.util.List;
import java.util.Set;

@Slf4j
@Component
@Getter
public class MybatisManager {
    @Autowired
    private ActivityMaterialMapper activityMaterialMapper;
    @Autowired
    private ResourcePositionMapper resourcePositionMapper;
    @Autowired
    private PromoteActivityMapper promoteActivityMapper;
    @Autowired
    private ResourceWhiteUserMapper resourceWhiteUserMapper;
    @Autowired
    private PromoteActivityHistoryActivityMapper promoteActivityHistoryActivityMapper;
    @Autowired
    private PromoteActivityStrategyHistoryActivityMapper promoteActivityStrategyHistoryActivityMapper;

    public Long deleteByMaterialIds(Set<Long> ids) {
        return activityMaterialMapper.deleteByIds(ids);
    }

    public int insert(ActivityMaterialDomain domain) {
        return activityMaterialMapper.insert(domain);

    }

    public int updateByPrimaryKeySelective(ActivityMaterialDomain domain) {
        return activityMaterialMapper.updateByPrimaryKeySelective(domain);
    }

    public int insertSelective(PromoteActivityDomain domain) {
        return promoteActivityMapper.insertSelective(domain);
    }

    public int updateByPrimaryKeySelective(PromoteActivityDomain domain) {
        return promoteActivityMapper.updateByPrimaryKeySelective(domain);
    }

    public int insertSelective(PromoteActivityHistoryDomain domain) {
        return promoteActivityHistoryActivityMapper.insertSelective(domain);
    }

    public int updateByPrimaryKeySelective(PromoteActivityHistoryDomain domain) {
        return promoteActivityHistoryActivityMapper.updateByPrimaryKeySelective(domain);
    }

    public int updateActivityHistoryPriority(Integer priority, String code) {
        return promoteActivityHistoryActivityMapper.updateActivityHistoryPriority(priority, code);
    }

    public int updateActivityPeriod(String code, Date startTime, Date endTime) {
        return promoteActivityHistoryActivityMapper.updateActivityPeriod(code, startTime, endTime);
    }

    public int insert(PromoteActivityStrategyHistoryDomain domain) {
        return promoteActivityStrategyHistoryActivityMapper.insert(domain);
    }

    public Long deleteByActivityIdAndVersion(String activityCode, Integer activityVersion) {
        return promoteActivityStrategyHistoryActivityMapper.deleteByActivityIdAndVersion(activityCode, activityVersion);
    }

    public int insertSelective(ResourcePositionDomain domain) {
        return resourcePositionMapper.insertSelective(domain);
    }

    public int updateByPrimaryKeySelective(ResourcePositionDomain domain) {
        return resourcePositionMapper.updateByPrimaryKeySelective(domain);
    }

    public int updateByPrimaryKey(ResourcePositionDomain domain) {
        return resourcePositionMapper.updateByPrimaryKey(domain);
    }

    public int insertSelective(ResourceWhiteUserDomain domain) {
        return resourceWhiteUserMapper.insertSelective(domain);
    }

    public int updateByPrimaryKeySelective(ResourceWhiteUserDomain domain) {
        return resourceWhiteUserMapper.updateByPrimaryKeySelective(domain);
    }

    //read method
    public List<PromoteActivityHistoryDomain> selectActivityHistoryByExample(Example example) {
        return promoteActivityHistoryActivityMapper.selectByExample(example);
    }

    public List<PromoteActivityHistoryDomain> queryOrder(String activityCode) {
        return promoteActivityHistoryActivityMapper.queryOrder(activityCode);
    }


    public List<PromoteActivityHistoryDomain> selectActivityHistory(PromoteActivityHistoryDomain promoteActivityHistoryDomain) {
        return promoteActivityHistoryActivityMapper.select(promoteActivityHistoryDomain);
    }

    public PromoteActivityHistoryDomain selectOneActivityHistoryByExample(Example example) {
        return promoteActivityHistoryActivityMapper.selectOneByExample(example);
    }

    public PromoteActivityHistoryDomain selectPromoteActivityHistoryDomainByCode(String code, Integer version) {
        Example example = new Example(PromoteActivityHistoryDomain.class);
        example.createCriteria().andEqualTo("code", code).andEqualTo("version", version);
        return selectOneActivityHistoryByExample(example);
    }

    public Integer maxVersion(String code) {
        return promoteActivityHistoryActivityMapper.maxVersion(code);
    }

    public List<Integer> queryRecentVersion(String code, Integer limit) {
        return promoteActivityHistoryActivityMapper.queryRecentVersion(code, limit);
    }

    public List<PromoteActivityHistoryDomain> queryRecentActivity(String code, Integer limit) {
        return promoteActivityHistoryActivityMapper.queryRecentActivity(code, limit);
    }

    public Long countOfCode(String code) {
        return promoteActivityHistoryActivityMapper.countOfCode(code);
    }

    public int selectActivityHistoryCountByExample(Example example) {
        return promoteActivityHistoryActivityMapper.selectCountByExample(example);
    }

    public List<PromoteActivityDomain> selectActivityByExample(Example example) {
        return promoteActivityMapper.selectByExample(example);
    }

    public List<PromoteActivityDomain> selectActivity(PromoteActivityDomain promoteActivityDomain) {
        return promoteActivityMapper.select(promoteActivityDomain);
    }

    public int selectActivityCountByExample(Example example) {
        return promoteActivityMapper.selectCountByExample(example);
    }

    public PromoteActivityDomain selectOneActivityByExample(Example example) {
        return promoteActivityMapper.selectOneByExample(example);
    }

    public List<ActivityMaterialDomain> selectActivityMaterialByExample(Example example) {
        return activityMaterialMapper.selectByExample(example);
    }


    public PromoteActivityDomain getActivity(String code, String resourceCode) {
        Example example = new Example(PromoteActivityDomain.class);
        Example.Criteria criteria = example.createCriteria();
        criteria.andEqualTo("code", code);
        criteria.andEqualTo("resourceCode", resourceCode);
        return selectOneActivityByExample(example);
    }

    public ResourcePositionDomain selectResourcePositionByCode(String resourceCode) {
        return resourcePositionMapper.selectByCode(resourceCode);
    }

    public ResourcePositionDomain selectResourcePositionById(Long id) {
        return resourcePositionMapper.selectByPrimaryKey(id);
    }

    public ResourcePositionDomain selectResourcePositionOne(ResourcePositionDomain resourcePositionDomain) {
        return resourcePositionMapper.selectOne(resourcePositionDomain);
    }

    public int selectResourcePositionCountByExample(Example example) {
        return resourcePositionMapper.selectCountByExample(example);
    }

    public List<ResourcePositionDomain> selectAllResourcePosition() {
        return resourcePositionMapper.selectAll();
    }

    public List<ResourcePositionDomain> selectResourcePositionByExample(Example example) {
        return resourcePositionMapper.selectByExample(example);
    }

    public List<ResourcePositionDomain> selectResourcePositionByActiveCode(ResourcePageDto resourcePageDto) {
        return resourcePositionMapper.selectByActiveCode(resourcePageDto);
    }

    public List<ResourcePositionDomain> selectAllCodeConGroup() {
        return resourcePositionMapper.selectAllCodeConGroup();
    }

    public List<ResourcePositionDomain> selectAllCode() {
        return resourcePositionMapper.selectAllCode();
    }

    public List<PromoteActivityStrategyHistoryDomain> selectStrategyHistoryByExample(Example example) {
        return promoteActivityStrategyHistoryActivityMapper.selectByExample(example);
    }

    public List<ResourceWhiteUserDomain> selectResourceWhiteUserByExample(Example example) {
        return resourceWhiteUserMapper.selectByExample(example);
    }
}
