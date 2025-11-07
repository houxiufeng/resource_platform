package com.qunar.marketing.resource.platform.manager.controller;

import com.qunar.market.exception.ServiceException;
import com.qunar.marketing.resource.platform.manager.model.SelectOptionParam;
import com.qunar.marketing.resource.platform.manager.model.option.RuleActionVo;
import com.qunar.marketing.resource.platform.manager.service.ManagerApiService;
import com.qunar.marketing.resource.platform.position.model.dto.ActivityUpdateDto;
import com.qunar.marketing.resource.platform.position.model.vo.OptionVo;
import org.springframework.web.bind.annotation.*;
import qunar.web.spring.annotation.JsonBody;

import javax.annotation.Resource;
import java.util.List;

/**
 * 新活动编辑页接口
 * @Author zichengc.li
 * @Date 2025/1/3 16:43
 * @Description
 */
@RestController
@RequestMapping("/api/manage")
public class ManagerApiController {

    @Resource
    private ManagerApiService managerApiService;

    /**
     * 规则/行为加载模型
     * @return                  规则/行为模型
     * @throws ServiceException 异常
     */
    @JsonBody
    @GetMapping("/load/options")
    public RuleActionVo updateStatus() throws ServiceException {
        return managerApiService.loadOptions();
    }

    /**
     * 根据输入框值获取下拉框
     * @param param      请求参数
     * @return           下拉列表
     * @throws Exception 异常
     */
    @JsonBody
    @PostMapping("/select/options")
    public List<OptionVo.Option> selectOptions(@RequestBody SelectOptionParam param) throws Exception {
        return managerApiService.selectOptions(param);
    }

    /**
     * 规则/行为更新配置
     * @param activityUpdateDto 活动更新参数
     * @return                  true:更新成功
     */
    @JsonBody
    @PostMapping("/update/options")
    public boolean update(@RequestBody ActivityUpdateDto activityUpdateDto) {
        return managerApiService.updateOptions(activityUpdateDto);
    }
}
