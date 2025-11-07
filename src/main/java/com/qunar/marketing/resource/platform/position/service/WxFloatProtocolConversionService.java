package com.qunar.marketing.resource.platform.position.service;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.exception.ServiceException;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.enums.AppletBizEnum;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceGroupResult;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

@Service
@Slf4j
public class WxFloatProtocolConversionService implements ProtocolConversionService {

    @Resource
    private ClientDeliveryManager clientDeliveryManager;
    private static String WX_COUPON_BANNER_FLOAT = "wx_coupon_banner_float";

    @Override
    public Object protocolConversion(UserRequestContext userRequestContext) throws ServiceException {

        ResourceGroupResult resourceGroupResult = clientDeliveryManager.getResourceGroupResult(userRequestContext);
        if (resourceGroupResult == null || CollectionUtils.isEmpty(resourceGroupResult.getResources())) {
            return null;
        }
        List<ResourceResult> resources = resourceGroupResult.getResources();
        //资源位组只有2个资源位，否则不合法
        if (resources.size() != 2) {
            log.error("WxFloatProtocolConversionService size error, userName={}, resources={}", userRequestContext.getUserName(), JsonUtils.toJson(resources));
            QMonitor.recordOne("WxFloatProtocolConversionService_size_error");
            return null;
        }
        ResourceResult floatResource = resources.stream().filter(x -> WX_COUPON_BANNER_FLOAT.equals(x.getPosCode())).findFirst().orElse(null);

        if (CollectionUtils.isEmpty(floatResource.getSourceMaterial())) {
            return null;
        }
        List<JSONObject> sourceMaterial = floatResource.getSourceMaterial();
        JSONObject jsonObject = sourceMaterial.get(0);
        sort(jsonObject, userRequestContext.getBiz());
        return resourceGroupResult;
    }

    /**
     * 权益排序,删掉无用字段
     * @param jsonObject
     * @param biz
     */
    private void sort(JSONObject jsonObject, String biz) {
        if (StringUtils.isBlank(biz)) {
            return;
        }
        List<JSONObject> list = new ArrayList<>();
        String bizUrl = jsonObject.getString(biz.toLowerCase());
        //参数传过来的业务线排在最前面
        if (StringUtils.isNotBlank(bizUrl)) {
            JSONObject json = new JSONObject();
            json.put("name", biz.toLowerCase());
            json.put("url", bizUrl);
            list.add(json);
        }

        Arrays.stream(AppletBizEnum.values()).filter(x -> !AppletBizEnum.ALL.equals(x)
                && !x.getCode().equalsIgnoreCase(biz)
                && StringUtils.isNotBlank(jsonObject.getString(x.getCode().toLowerCase()))).forEach(x -> {
            JSONObject json = new JSONObject();
            String bizName = x.getCode().toLowerCase();
            json.put("name", bizName);
            json.put("url", jsonObject.getString(bizName));
            list.add(json);
        });

        jsonObject.put("equityImgs", list);
        //删除掉多余的字段，前端不关心
        Arrays.stream(AppletBizEnum.values()).filter(x -> !AppletBizEnum.ALL.equals(x)).forEach(x -> jsonObject.remove(x.getCode().toLowerCase()));

    }

}
