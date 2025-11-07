package com.qunar.marketing.resource.platform.position.service.materialDashboard;


import com.qunar.marketing.resource.platform.position.model.CustomColumn;
import com.qunar.marketing.resource.platform.position.model.dto.MaterialDashBoardExposureDetailDto;
import com.qunar.marketing.resource.platform.position.model.dto.MaterialDashBoardQueryDataDto;
import com.qunar.marketing.resource.platform.position.model.param.MaterialDashBoardExposureParam;
import com.qunar.marketing.resource.platform.position.model.param.MaterialDashBoardListParam;
import com.qunar.marketing.resource.platform.position.model.vo.MaterialDashBoardDropDownBoxVo;

import java.util.List;
import java.util.Map;

/**
 * 资源位素材看板service
 */
public interface MaterialDashBoardService {
    MaterialDashBoardQueryDataDto queryData(MaterialDashBoardListParam materialDashBoardParam);

    List<CustomColumn> getCustomColumnList();

    MaterialDashBoardExposureDetailDto queryDetail(MaterialDashBoardExposureParam materialDashBoardExposureParam);

    List<MaterialDashBoardDropDownBoxVo.BizLineBox> queryBizLineDropDownBoxData();

    List<MaterialDashBoardDropDownBoxVo.ResourceBox> queryResourceDropDownBoxData();

    Map<String,List<MaterialDashBoardDropDownBoxVo.ActivityBox>> queryActivityDropDownBoxData();
}
