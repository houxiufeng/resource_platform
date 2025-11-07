package com.qunar.marketing.resource.platform.position.controller;

import com.google.common.base.Joiner;
import com.google.common.base.Splitter;
import com.google.common.collect.Lists;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.exception.RequestParamException;
import com.qunar.marketing.resource.platform.position.config.IdentityStrategyConfig;
import com.qunar.marketing.resource.platform.position.model.CustomColumn;
import com.qunar.marketing.resource.platform.position.model.dto.MaterialDashBoardExposureDetailDto;
import com.qunar.marketing.resource.platform.position.model.dto.MaterialDashBoardQueryDataDto;
import com.qunar.marketing.resource.platform.position.model.dto.MaterialDashboardEsDto;
import com.qunar.marketing.resource.platform.position.model.param.MaterialDashBoardExposureParam;
import com.qunar.marketing.resource.platform.position.model.param.MaterialDashBoardListParam;
import com.qunar.marketing.resource.platform.position.model.vo.MaterialDashBoardDropDownBoxVo;
import com.qunar.marketing.resource.platform.position.model.vo.MaterialDashBoardExposureDetailVo;
import com.qunar.marketing.resource.platform.position.model.vo.MaterialDashBoardListVo;
import com.qunar.marketing.resource.platform.position.model.vo.MaterialDashBoardVo;
import com.qunar.marketing.resource.platform.position.service.materialDashboard.MaterialDashBoardService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import qunar.web.spring.annotation.JsonBody;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.qunar.marketing.resource.platform.common.constants.CommonConstant.SPLIT_COMMA;
import static com.qunar.marketing.resource.platform.position.enums.BusinessTypeEnum.getBizMap;


@RestController
@RequestMapping("/api/online/material")
@Slf4j
public class MaterialDashBoardController {


    @Resource
    private MaterialDashBoardService materialDashBoardService;

    /**
     * 线上状态面板-查询接口（动态列表）
     */
    @JsonBody(exConverter = RequestParamException.class)
    @PostMapping("/list")
    public MaterialDashBoardListVo list(@Validated @RequestBody MaterialDashBoardListParam materialDashBoardParam) {
        // 参数校验
        // 获取自定义表头列
        List<CustomColumn> customColumnList = materialDashBoardService.getCustomColumnList();
        // 业务查询
        MaterialDashBoardQueryDataDto materialDashBoardQueryDataDto = materialDashBoardService.queryData(materialDashBoardParam);
        if (materialDashBoardQueryDataDto == null) {
            return new MaterialDashBoardListVo(0, Lists.newArrayList(), customColumnList);
        }

        // 转换结果
        List<MaterialDashboardEsDto> materialDashboardEsDtoList = materialDashBoardQueryDataDto.getMaterialDashboardEsDtoList();
        List<MaterialDashBoardVo> materialDashBoardVoList = conversionResult(materialDashboardEsDtoList);
        // 组装结果
        return new MaterialDashBoardListVo(materialDashBoardQueryDataDto.getTotalCount(), materialDashBoardVoList, customColumnList);
    }

    /**
     * 线上状态面板-查询接口（动态列表）
     */
    @JsonBody(exConverter = RequestParamException.class)
    @PostMapping("/exposure/detail")
    public MaterialDashBoardExposureDetailVo detail(@Validated @RequestBody MaterialDashBoardExposureParam materialDashBoardExposureParam) {
        // 参数校验
        // 业务查询
        MaterialDashBoardExposureDetailDto materialDashBoardExposureDetailDto = materialDashBoardService.queryDetail(materialDashBoardExposureParam);
        // 组装结果

        return MaterialDashBoardExposureDetailVo.builder()
                .strategyId(materialDashBoardExposureParam.getStrategyId())
                .type(materialDashBoardExposureParam.getType())
                .version(materialDashBoardExposureParam.getVersion())
                .xData(materialDashBoardExposureDetailDto.getXData())
                .yData(materialDashBoardExposureDetailDto.getYData()).build();
    }

    /**
     * 资源位、天天有券、业务线下拉框查询
     */
    @JsonBody()
    @GetMapping("/box")
    public MaterialDashBoardDropDownBoxVo getDropDownBoxData() {
        // 业务查询
        // 查询业务线下拉框
        List<MaterialDashBoardDropDownBoxVo.BizLineBox> bizLineBox = materialDashBoardService.queryBizLineDropDownBoxData();
        // 查询资源位下拉框
        List<MaterialDashBoardDropDownBoxVo.ResourceBox> resourceBox = materialDashBoardService.queryResourceDropDownBoxData();
        // 查询活动下拉框
        Map<String, List<MaterialDashBoardDropDownBoxVo.ActivityBox>> activityBox = materialDashBoardService.queryActivityDropDownBoxData();

        //组装返回值
        return new MaterialDashBoardDropDownBoxVo(resourceBox, activityBox, bizLineBox);
    }

    private List<MaterialDashBoardVo> conversionResult(List<MaterialDashboardEsDto> materialDashboardEsDtoList) {
        List<MaterialDashBoardVo> materialDashBoardVoList = Lists.newArrayList();
        try {
            for (MaterialDashboardEsDto materialDashboardEsDto : materialDashboardEsDtoList) {
                MaterialDashBoardVo materialDashBoardVo = new MaterialDashBoardVo();
                BeanUtils.copyProperties(materialDashboardEsDto,materialDashBoardVo);

                // abtest tagger 转换
                translateAbtestAndTagger(materialDashboardEsDto,materialDashBoardVo);

                // 业务线 身份 英文转中文
                translateBizAndIdentity(materialDashBoardVo);

                //添加到集合
                materialDashBoardVoList.add(materialDashBoardVo);
            }
        } catch (Exception e) {
            log.error("resource_platform_conversion_result_error", e);
            QMonitor.recordOne("resource_platform_conversion_result_error");
            return Lists.newArrayList();
        }
        return materialDashBoardVoList;
    }

    private void translateAbtestAndTagger(MaterialDashboardEsDto materialDashboardEsDto, MaterialDashBoardVo materialDashBoardVo) {
        if (CollectionUtils.isNotEmpty(materialDashboardEsDto.getExpIdAndBucketsList())){
            List<String> expIdAndBuckets = materialDashboardEsDto.getExpIdAndBucketsList().stream()
                    .map(expData -> expData.getExpId() + "—" + expData.getBuckets())
                    .collect(Collectors.toList());
            materialDashBoardVo.setExpIdAndBuckets(expIdAndBuckets);
        }else {
            materialDashBoardVo.setExpIdAndBuckets(Lists.newArrayList());
        }

        if (CollectionUtils.isNotEmpty(materialDashboardEsDto.getTagCodeAndMatchesList())){
            List<String> tagCodeAndMatches = materialDashboardEsDto.getTagCodeAndMatchesList().stream()
                    .map(expData -> expData.getTagCode() + "—" + expData.getTagMatch())
                    .collect(Collectors.toList());
            materialDashBoardVo.setTagCodeAndMatches(tagCodeAndMatches);
        }else {
            materialDashBoardVo.setTagCodeAndMatches(Lists.newArrayList());
        }

    }

    /**
     * 翻译中英文
     *
     * @param materialDashBoardVo
     */
    private void translateBizAndIdentity(MaterialDashBoardVo materialDashBoardVo) {
        String belongBizStr = materialDashBoardVo.getBelongBiz();
        String identityStr = materialDashBoardVo.getIdentity();
        if (StringUtils.isNotBlank(belongBizStr)){
            List<String> belongBizList = Splitter.on(SPLIT_COMMA).trimResults().omitEmptyStrings().splitToList(belongBizStr);
            Map<String, String> bizMap = getBizMap();
            materialDashBoardVo.setBelongBiz(Joiner.on(SPLIT_COMMA)
                    .join(belongBizList.stream().map(bizMap::get).collect(Collectors.toList())));
        }else {
            materialDashBoardVo.setBelongBiz(StringUtils.EMPTY);
        }

        if (StringUtils.isNotBlank(identityStr)){
            List<String> identityList = Splitter.on(SPLIT_COMMA).trimResults().omitEmptyStrings().splitToList(identityStr);
            Map<String, String> identityDescMap = IdentityStrategyConfig.identityDescMap;
            materialDashBoardVo.setIdentity(Joiner.on(SPLIT_COMMA)
                    .join(identityList.stream().map(identityDescMap::get).collect(Collectors.toList())));
        }else {
            materialDashBoardVo.setIdentity(StringUtils.EMPTY);
        }
    }
}
