package com.qunar.marketing.resource.platform.position.service;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.qunar.market.exception.ServiceException;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.model.AvailableCoupon;
import com.qunar.marketing.resource.platform.common.model.CouponData;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceGroupResult;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Optional;

@Service
@Slf4j
public class WxPopUpCardProtocolConversionService implements ProtocolConversionService {

    @Resource
    private ClientDeliveryManager clientDeliveryManager;

    @Override
    public Object protocolConversion(UserRequestContext userRequestContext) throws ServiceException {

        ResourceGroupResult resourceGroupResult = clientDeliveryManager.getResourceGroupResult(userRequestContext);
        if (resourceGroupResult == null || CollectionUtils.isEmpty(resourceGroupResult.getResources())) {
            return null;
        }
        List<ResourceResult> resources = resourceGroupResult.getResources();
        ResourceResult resourceResult = resources.get(0);

        if (CollectionUtils.isEmpty(resourceResult.getSourceMaterial())) {
            return null;
        }
        List<JSONObject> sourceMaterial = resourceResult.getSourceMaterial();
        JSONObject jsonObject = sourceMaterial.get(0);
        fillBgImg(jsonObject);
        return resourceGroupResult;
    }

    /**
     * 1.根据券数量，选择填充背景图
     * 2.根据高亮标识，填充高亮图片
     * 3.删掉字段定义背景图,前端不关心
     */
    private void fillBgImg(JSONObject jsonObject) {
        if (jsonObject.getJSONObject("couponData") == null
                || jsonObject.getJSONObject("couponData").getJSONArray("success") == null
                || jsonObject.getJSONObject("couponData").getJSONArray("success").size() == 0) {
            return;
        }

        //计算券数量
        CouponData couponData = JsonUtils.fromJson(JsonUtils.toJson(jsonObject.getJSONObject("couponData")), CouponData.class);
        List<AvailableCoupon> success = couponData.getSuccess();
        Integer couponCount = success.size();
        //根据券数量，选择填充背景图
        if (couponCount > 3) {
            jsonObject.put("imageUrl", jsonObject.get("moreSizeBgImg"));
        } else if (couponCount == 3) {
            jsonObject.put("imageUrl", jsonObject.get("threeSizeBgImg"));
        } else if (couponCount <= 2) {
            jsonObject.put("imageUrl", jsonObject.get("twoSizeBgImg"));
        }

        //根据高亮标识，填充高亮图片
        for (int i = 0; i < success.size(); i++) {
            AvailableCoupon data = success.get(i);
            AvailableCoupon.BizProperty bizProperty = data.getBizProperty();
            if (bizProperty == null) {
                bizProperty = new AvailableCoupon.BizProperty();
                data.setBizProperty(bizProperty);
            }
            Boolean highLight = Optional.ofNullable(data.getExtendParam()).map(x -> "true".equals(x.get("highLight"))).orElse(false);
            if (highLight) {
                bizProperty.setImgUrl(jsonObject.getString("highLightBgImg"));
            } else {
                bizProperty.setImgUrl(jsonObject.getString("bgImg"));
            }
        }
        jsonObject.put("couponData", couponData);

        //删掉字段定义背景图，前端不关心这些字段
        jsonObject.remove("moreSizeBgImg");
        jsonObject.remove("threeSizeBgImg");
        jsonObject.remove("twoSizeBgImg");
        jsonObject.remove("highLightBgImg");
        jsonObject.remove("bgImg");
    }


}
