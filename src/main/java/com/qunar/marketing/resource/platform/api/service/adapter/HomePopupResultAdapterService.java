package com.qunar.marketing.resource.platform.api.service.adapter;

import com.alibaba.fastjson.JSONObject;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.enums.AppHomePagePopupTypeEnum;
import com.qunar.marketing.resource.platform.position.model.vo.AppHomePagePopupVo;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceGroupResult;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * 我的页面弹窗资源位结果适配
 *
 * @Author huihui.yan
 * @Date 2025/1/21
 * @Description
 */

@Slf4j
@Service("HomePopupResultAdapterService")
public class HomePopupResultAdapterService implements ResultAdapterService {

    private static final String HY_POPUP_KEY = "hyPopupURL";


    @Override
    public AppHomePagePopupVo adapter(UserRequestContext userRequestContext, ResourceGroupResult resourcePositionResult) {
        if (resourcePositionResult == null || CollectionUtils.isEmpty(resourcePositionResult.getResources())) {
            log.info("home_page_popup_result_null, userId={}，resourceCode={}", userRequestContext.getUserId(), userRequestContext.getResourcePosCode());
            QMonitor.recordOne("home_page_popup_result_null");
            return null;
        }
        // 解析命中素材
        ResourceResult resourceResult = (ResourceResult) resourcePositionResult.getResources().get(0);
        JSONObject material = (JSONObject) Optional.ofNullable(resourceResult.getSourceMaterial()).map(x -> x.get(0)).orElse(null);
        if (material == null) {
            log.info("首页弹窗结果解析失败, userId={}，resourceCode={}", userRequestContext.getUserId(), userRequestContext.getResourcePosCode());
            QMonitor.recordOne("home_page_popup_parse_error");
            return null;
        }
        // 判断弹窗类型，1：单图单Lottie，2：hy页面弹窗, 4: 全屏弹框
        boolean isHyPopup = material.containsKey(HY_POPUP_KEY);
        JSONObject couponData = material.getJSONObject("couponData");
        Optional.ofNullable(couponData).ifPresent(item -> item.put("type", material.get("bizName")));
        return AppHomePagePopupVo.builder()
                .homePopType(getPopType(isHyPopup, material))
                .jumpURL(isHyPopup ? material.getString(HY_POPUP_KEY) : material.getString("jumpURL"))
                .lottieURL(material.getString("lottieURL"))
                .imgURL(material.getString("imgURL"))
                .bizName(material.getString("bizName"))
                .loopPlay(Optional.ofNullable(material.getBoolean("loopPlay")).orElse(false))
                .hyPopupData(couponData).build();
    }

    private int getPopType(boolean isHyPopup, JSONObject material) {
        if (isHyPopup) {
            return AppHomePagePopupTypeEnum.HY_PAGE.getCode();
        }
        if (material.getIntValue("popType") == AppHomePagePopupTypeEnum.FULL_SCREEN.getCode()) {
            return AppHomePagePopupTypeEnum.FULL_SCREEN.getCode();
        }
        return AppHomePagePopupTypeEnum.SINGLE_IMAGE_LOTTIE.getCode();
    }


}
