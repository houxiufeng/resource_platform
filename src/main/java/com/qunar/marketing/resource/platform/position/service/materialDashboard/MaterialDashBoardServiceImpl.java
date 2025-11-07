package com.qunar.marketing.resource.platform.position.service.materialDashboard;


import com.fasterxml.jackson.databind.JavaType;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.qunar.cloudnative.sig.executor.util.CollectionUtils;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JodaTimeUtils;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.constants.CommonConstant;
import com.qunar.marketing.resource.platform.common.enums.ESIndexEnum;
import com.qunar.marketing.resource.platform.position.handler.es.MaterialDashboardDetailEsHandler;
import com.qunar.marketing.resource.platform.position.handler.es.MaterialDashboardListEsHandler;
import com.qunar.marketing.resource.platform.position.model.CustomColumn;
import com.qunar.marketing.resource.platform.position.model.dto.MaterialDashBoardExposureDetailDto;
import com.qunar.marketing.resource.platform.position.model.dto.MaterialDashBoardQueryDataDto;
import com.qunar.marketing.resource.platform.position.model.dto.MaterialDashboardEsDto;
import com.qunar.marketing.resource.platform.position.model.param.MaterialDashBoardExposureParam;
import com.qunar.marketing.resource.platform.position.model.param.MaterialDashBoardListParam;
import com.qunar.marketing.resource.platform.position.model.vo.MaterialDashBoardDropDownBoxVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.springframework.stereotype.Service;
import qunar.tc.qconfig.client.spring.QMapConfig;

import javax.annotation.Resource;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@Slf4j
public class MaterialDashBoardServiceImpl implements MaterialDashBoardService {
    @QMapConfig(value = "materialDashboard.properties", key = "activity_version_list_contentId", defaultValue = "24438")
    private String activityVersionListContentId;
    @QMapConfig(value = "materialDashboard.properties", key = "activity_version_detail_contentId", defaultValue = "24377")
    public static String activityVersionDetailContentId;
    @QMapConfig(value = "materialDashboard.properties", key = "resource_platform_mofang_uri", defaultValue = "http://mofang.corp.qunar.com/rock/frame/22170")
    public static String resourcePlatformMofangUri;
    @QMapConfig(value = "materialDashboard.properties", key = "material_dashboard_custom_column", defaultValue = "[]")
    private String materialDashboardCustomColumn;

    @QMapConfig(value = "materialDashboard.properties", key = "material_dashboard_bizline_box", defaultValue = "[]")
    private String materialDashboardBizlineBox;

    @QMapConfig(value = "materialDashboard.properties", key = "material_dashboard_resource_box", defaultValue = " []")
    private String materialDashboardResourceBox;
    @QMapConfig(value = "materialDashboard.properties", key = "material_dashboard_activity_box", defaultValue = "{}")
    private String materialDashboardActivityBox;

    @Resource
    private MaterialDashboardListEsHandler materialDashboardListEsHandler;
    @Resource
    private MaterialDashboardDetailEsHandler materialDashboardDetailEsHandler;

    @Override
    public List<CustomColumn> getCustomColumnList() {
        if (StringUtils.isBlank(materialDashboardCustomColumn)) {
            log.error("get_material_dashboard_custom_column_null");
            QMonitor.recordOne("get_material_dashboard_custom_column_null");
            return Lists.newArrayList();
        }

        JavaType javaType = JsonUtils.buildCollectionType(List.class, CustomColumn.class);
        return JsonUtils.fromJson(materialDashboardCustomColumn, javaType);
    }

    @Override
    public MaterialDashBoardExposureDetailDto queryDetail(MaterialDashBoardExposureParam materialDashBoardExposureParam) {
        List<String> queryTimeRangeList = buildQueryTimeRangeList(materialDashBoardExposureParam.getStartTime(), materialDashBoardExposureParam.getEndTime());
        return materialDashboardDetailEsHandler.queryExposureData(queryTimeRangeList, materialDashBoardExposureParam);
    }

    @Override
    public List<MaterialDashBoardDropDownBoxVo.BizLineBox> queryBizLineDropDownBoxData() {
        if (StringUtils.isBlank(materialDashboardBizlineBox)) {
            log.error("查询业务线下拉列表为空，请检查qconfig=material_dashboard_bizline_box");
            QMonitor.recordOne("get_material_dashboard_bizline_box_null");
            return Lists.newArrayList();
        }

        JavaType javaType = JsonUtils.buildCollectionType(List.class, MaterialDashBoardDropDownBoxVo.BizLineBox.class);
        return JsonUtils.fromJson(materialDashboardBizlineBox, javaType);

    }

    @Override
    public List<MaterialDashBoardDropDownBoxVo.ResourceBox> queryResourceDropDownBoxData() {
        if (StringUtils.isBlank(materialDashboardResourceBox)) {
            log.error("查询资源位下拉列表为空，请检查qconfig=material_dashboard_resource_box");
            QMonitor.recordOne("get_material_dashboard_Resource_box_null");
            return Lists.newArrayList();
        }

        JavaType javaType = JsonUtils.buildCollectionType(List.class, MaterialDashBoardDropDownBoxVo.ResourceBox.class);
        return JsonUtils.fromJson(materialDashboardResourceBox, javaType);
    }

    @Override
    public Map<String, List<MaterialDashBoardDropDownBoxVo.ActivityBox>> queryActivityDropDownBoxData() {
        if (StringUtils.isBlank(materialDashboardActivityBox)) {
            log.error("查询活动下拉列表为空，请检查qconfig=material_dashboard_activity_box");
            QMonitor.recordOne("get_material_dashboard_activity_box_null");
            return Maps.newHashMap();
        }

        JavaType javaType = JsonUtils.buildMapType(Map.class, JsonUtils.buildType(String.class), JsonUtils.buildCollectionType(List.class, MaterialDashBoardDropDownBoxVo.ActivityBox.class));
        return JsonUtils.fromJson(materialDashboardActivityBox, javaType);
    }

    @Override
    public MaterialDashBoardQueryDataDto queryData(MaterialDashBoardListParam materialDashBoardParam) {
        // 获取时间列表 组装indexName使用
        List<String> indexNameList = buildIndexName(materialDashBoardParam.getStartTime(), materialDashBoardParam.getEndTime());
        if (CollectionUtils.isEmpty(indexNameList)) {
            return null;
        }
        // 过滤不存在的索引
        indexNameList = indexNameList.stream().filter(indexName -> materialDashboardListEsHandler.indexIsExist(indexName)).collect(Collectors.toList());
        if (CollectionUtils.isEmpty(indexNameList)) {
            log.info("material_dashboard_index_list_null,startTime={},endTime={}", materialDashBoardParam.getStartTime(), materialDashBoardParam.getEndTime());
            QMonitor.recordOne("material_dashboard_index_list_null");
            return null;
        }

        // 聚合查询
        MaterialDashBoardQueryDataDto materialDashBoardQueryDataDto = materialDashboardListEsHandler.searchMultipleIndexes(indexNameList, materialDashBoardParam);
        if (Objects.isNull(materialDashBoardQueryDataDto)) {
            return null;
        }
        // 替换操作按钮的url
        replaceUrl(materialDashBoardQueryDataDto.getMaterialDashboardEsDtoList());

        return materialDashBoardQueryDataDto;
    }

    //http://mofang.corp.qunar.com/rock/frame/22170
    //list http://mofang.corp.qunar.com/rock/frame/22170?contentId=24438&rockMenuKey=marketingDeployment&activityCode=toolPosition
    //detail http://mofang.corp.qunar.com/rock/frame/22170?contentId=24377&rockMenuKey=marketingDeployment&type=upgrade&source=history&activityCode=toolPosition&version=7&resourceCode=toolPosition
    private void replaceUrl(List<MaterialDashboardEsDto> materialList) {
        if (CollectionUtils.isEmpty(materialList)) {
            return;
        }

        for (MaterialDashboardEsDto materialDashboardEsDto : materialList) {
            String versionRecordUrl = resourcePlatformMofangUri + "?contentId=" + activityVersionListContentId + "&rockMenuKey=marketingDeployment&activityCode=" + materialDashboardEsDto.getActivityCode();
            materialDashboardEsDto.setVersionRecordUrl(versionRecordUrl);
            String toUpdateUrl = resourcePlatformMofangUri + "?contentId=" + activityVersionDetailContentId + "&rockMenuKey=marketingDeployment&type=upgrade&source=history&activityCode=" + materialDashboardEsDto.getActivityCode()
                    + "&version=" + materialDashboardEsDto.getVersion() + "&resourceCode=" + materialDashboardEsDto.getResourceCode();
            materialDashboardEsDto.setToUpdateUrl(toUpdateUrl);
        }
    }

    private List<String> buildIndexName(Date startTime, Date endTime) {
        List<String> indexNameLists = Lists.newArrayList();
        // 计算时间间隔
        Integer timeGap = JodaTimeUtils.diffDay(startTime, endTime);
        // 获取需要查询的索引
        for (int i = 0; i <= timeGap; i++) {
            Date date = JodaTimeUtils.addDay(startTime, i);
            String indexName = CommonConstant.UNDERLINE_JOINER.join(ESIndexEnum.MATERIAL_DASHBOARD.getIndexName(),
                    JodaTimeUtils.format(date, JodaTimeUtils.FORMAT_YYYY_MM_DD)).intern();
            indexNameLists.add(indexName);
        }
        return indexNameLists;
    }

    private List<String> buildQueryTimeRangeList(Date startTime, Date endTime) {
        List<String> queryTimeRangeList = Lists.newArrayList();
        // 计算时间间隔
        Integer timeGap = JodaTimeUtils.diffDay(startTime, endTime);
        // 获取需要查询的索引
        for (int i = 0; i <= timeGap; i++) {
            Date date = JodaTimeUtils.addDay(startTime, i);
            String queryTime = JodaTimeUtils.format(date, JodaTimeUtils.FORMAT_YYYY_MM_DD);
            queryTimeRangeList.add(queryTime);
        }
        return queryTimeRangeList;
    }

}
