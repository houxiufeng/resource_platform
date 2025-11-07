package com.qunar.marketing.resource.platform.position.service;

import com.alibaba.fastjson.JSONObject;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.exception.ServiceException;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.enums.AppHomePagePopupTypeEnum;
import com.qunar.marketing.resource.platform.position.model.vo.AppHomePagePopupVo;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceGroupResult;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Optional;

/**
 * APP首页弹窗协议转化类
 * @author xiaokai.lin
 * @date 2024/11/13 10:33
 */
@Slf4j
@Service
public class HomePagePopupProtocolConversionService implements ProtocolConversionService {

    @Resource
    private ClientDeliveryManager clientDeliveryManager;

    private static final String HY_POPUP_KEY = "hyPopupURL";

    @Override
    public Object protocolConversion(UserRequestContext userRequestContext) throws ServiceException {
        // 获取命中素材
        String userId = userRequestContext.getUserIdentifierId();
        ResourceGroupResult resourceGroupResult = clientDeliveryManager.getResourceGroupResult(userRequestContext);
        if (resourceGroupResult == null || CollectionUtils.isEmpty(resourceGroupResult.getResources())) {
            log.info("home_page_popup_result_null, userId:{}", userId);
            QMonitor.recordOne("home_page_popup_result_null");
            return null;
        }
        // 解析命中素材
        ResourceResult resourceResult = (ResourceResult) resourceGroupResult.getResources().get(0);
        JSONObject material = (JSONObject) Optional.ofNullable(resourceResult.getSourceMaterial()).map(x -> x.get(0)).orElse(null);
        if (material == null) {
            log.info("home_page_popup_parse_error, userId:{}", userId);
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
