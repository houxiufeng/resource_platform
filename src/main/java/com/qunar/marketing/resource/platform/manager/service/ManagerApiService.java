package com.qunar.marketing.resource.platform.manager.service;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.exception.ServiceException;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.enums.ErrorEnum;
import com.qunar.marketing.resource.platform.manager.config.ActionOptionModelConfig;
import com.qunar.marketing.resource.platform.manager.config.RuleOptionModelConfig;
import com.qunar.marketing.resource.platform.manager.enums.OptionTypeEnum;
import com.qunar.marketing.resource.platform.manager.model.SelectOptionParam;
import com.qunar.marketing.resource.platform.manager.model.option.ActionModel;
import com.qunar.marketing.resource.platform.manager.model.option.RuleActionVo;
import com.qunar.marketing.resource.platform.manager.model.option.RuleModel;
import com.qunar.marketing.resource.platform.position.domain.PromoteActivityStrategyHistoryDomain;
import com.qunar.marketing.resource.platform.position.mapper.PromoteActivityStrategyHistoryActivityMapper;
import com.qunar.marketing.resource.platform.position.model.dto.ActivityStrategyUpdateDto;
import com.qunar.marketing.resource.platform.position.model.dto.ActivityUpdateDto;
import com.qunar.marketing.resource.platform.position.model.vo.OptionVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import tk.mybatis.mapper.entity.Example;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * 新活动编辑页接口
 *
 * @Author zichengc.li
 * @Date 2025/1/3 16:47
 * @Description
 */
@Slf4j
@Service
public class ManagerApiService {

    private static final String MATERIAL_NAME = "materialName";

    @Resource
    private PromoteActivityStrategyHistoryActivityMapper promoteActivityStrategyHistoryActivityMapper;

    /**
     * 规则/行为加载模型
     *
     * @return 规则/行为模型
     * @throws ServiceException 异常
     */
    public RuleActionVo loadOptions() throws ServiceException {
        // 加载规则数据模型
        RuleModel ruleOptionModel = RuleOptionModelConfig.getConfig();
        if (Objects.isNull(ruleOptionModel)) {
            QMonitor.recordOne("manage_load_rule_option_model_empty");
            throw new ServiceException(ErrorEnum.SCHEMA_DEFINE_ERROR.getCode(), ErrorEnum.SCHEMA_DEFINE_ERROR.getMessage());
        }

        // 加载行为数据模型
        ActionModel actionOptionModel = ActionOptionModelConfig.getConfig();
        if (Objects.isNull(actionOptionModel)) {
            QMonitor.recordOne("manage_load_action_option_model_empty");
            throw new ServiceException(ErrorEnum.SCHEMA_DEFINE_ERROR.getCode(), ErrorEnum.SCHEMA_DEFINE_ERROR.getMessage());
        }

        // 构造模型结果
        return RuleActionVo.builder().actionOptionModel(actionOptionModel).ruleOptionModel(ruleOptionModel).build();
    }

    /**
     * 根据输入框值获取下拉框
     *
     * @param param 参数
     * @return 下拉列表
     * @throws Exception 异常
     */
    public List<OptionVo.Option> selectOptions(SelectOptionParam param) throws Exception {
        OptionTypeEnum enumByCode = OptionTypeEnum.getEnumByCode(param.getType());
        if (enumByCode == null) {
            throw new ServiceException(ErrorEnum.NOT_FIND_REQUEST_URL.getCode(), ErrorEnum.NOT_FIND_REQUEST_URL.getMessage());
        }
        return enumByCode.getOptions(param);
    }

    /**
     * 规则/行为更新配置
     * @param activityUpdateDto 活动更新参数
     * @return                  true:更新成功
     */
    public boolean updateOptions(ActivityUpdateDto activityUpdateDto) {
        String activityCode = activityUpdateDto.getCode();
        for (ActivityStrategyUpdateDto strategyUpdateDto : activityUpdateDto.getStrategyUpdateDtos()) {
            try {
                Example example = new Example(PromoteActivityStrategyHistoryDomain.class);
                example.createCriteria().andEqualTo("activityCode", activityCode)
                        .andEqualTo("activityVersion", activityUpdateDto.getPreVersion())
                        .andEqualTo("id", strategyUpdateDto.getId());
                PromoteActivityStrategyHistoryDomain strategyHistoryDomain = new PromoteActivityStrategyHistoryDomain();
                strategyHistoryDomain.setRuleConfig(JsonUtils.toJson(strategyUpdateDto.getRuleExpression()));
                strategyHistoryDomain.setActionConfig(JsonUtils.toJson(strategyUpdateDto.getActionExpression()));
                promoteActivityStrategyHistoryActivityMapper.updateByExampleSelective(strategyHistoryDomain, example);
            } catch (Exception e) {
                log.error("update_options_error, code={}", activityCode, e);
                QMonitor.recordOne("update_options_error");
                return false;
            }
        }
        return true;
    }
}
