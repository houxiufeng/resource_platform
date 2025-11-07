package com.qunar.marketing.resource.platform.api.service;

import com.alibaba.fastjson.JSONObject;
import com.google.common.collect.Lists;
import com.qunar.market.exception.ServiceException;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.api.service.render.AbstractResourceRender;
import com.qunar.marketing.resource.platform.api.service.render.CommonResourceRender;
import com.qunar.marketing.resource.platform.engine.model.ActionExecuteResult;
import com.qunar.marketing.resource.platform.position.domain.ResourcePositionDomain;
import com.qunar.marketing.resource.platform.position.engine.enums.CardTypeEnum;
import com.qunar.marketing.resource.platform.position.engine.vo.UserRequestContext;
import com.qunar.marketing.resource.platform.position.model.vo.ContentCommonConfigVo;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceGroupResult;
import com.qunar.marketing.resource.platform.position.model.vo.ResourceResult;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @Author zichengc.li
 * @Date 2024/12/11 11:30
 * @Description 渲染处理
 */
@Slf4j
@Service
public class RenderProcessService<R extends ContentCommonConfigVo> {

    @Resource
    private Map<String, AbstractResourceRender<R>> resourceRenderMap;


    /**
     * 素材渲染
     *
     * @param reqContext   请求参数
     * @param actionResult 行为执行结果
     * @return
     * @throws ServiceException
     */
    public ResourceGroupResult<R> render(UserRequestContext reqContext, ActionExecuteResult actionResult) throws ServiceException {
        // 初始化渲染结果
        ResourceResult<R> renderResult = initRenderResult(actionResult);

        // 反序列化素材
        List<JSONObject> materials = convertToJsonList(actionResult.getStrategyConfig().getContentConfig());

        // 获取渲染器
        List<AbstractResourceRender<R>> renderers = getRenderer(actionResult);

        // 进行素材渲染
        for (AbstractResourceRender<R> renderer : renderers) {
            renderer.render(reqContext, actionResult, materials, renderResult);
        }

        // 返回渲染结果
        renderResult.setSourceMaterial(materials);
        ResourceGroupResult<R> resourceGroupResult = new ResourceGroupResult<>();
        resourceGroupResult.setResources(Collections.singletonList(renderResult));
        return resourceGroupResult;
    }


    /**
     * 素材渲染（兜底）
     *
     * @param resourcePositionConfig 资源位配置
     * @return
     */
    public ResourceResult renderForBackUp(ResourcePositionDomain resourcePositionConfig) {
        ResourceResult renderResult = new ResourceResult();
        renderResult.setBackUp(true);
        renderResult.setPosCode(resourcePositionConfig.getCode());
        // 轮播间隔添加默认值
        renderResult.setRotationInterval(5000);
        renderResult.setType(CardTypeEnum.RESOURCE);
        renderResult.setSourceMaterial(Lists.newArrayList(JsonUtils.fromJson(resourcePositionConfig.getBackupConfigContent(), JSONObject.class)));
        return renderResult;
    }


    /**
     * 获取渲染器
     *
     * @param actionResult 行为执行结果
     * @return
     */
    public List<AbstractResourceRender<R>> getRenderer(ActionExecuteResult actionResult) {
        // 过滤出满足条件的渲染器
        List<AbstractResourceRender<R>> renderers = resourceRenderMap.values().stream().filter(r -> r.check(actionResult)).collect(Collectors.toList());
        // 如果为空，则走兜底的通用渲染器
        if (CollectionUtils.isEmpty(renderers)) {
            renderers.add(resourceRenderMap.get(CommonResourceRender.class.getSimpleName()));
        }
        return renderers;
    }


    /**
     * 转换为json对象
     *
     * @param contentConfig 素材内容
     * @return
     */
    protected List<JSONObject> convertToJsonList(String contentConfig) {
        return JsonUtils.fromJson(contentConfig, JsonUtils.buildCollectionType(List.class, JSONObject.class));
    }


    /**
     * 初始化渲染结果
     *
     * @param actionResult 行为执行结果
     * @return
     */
    protected ResourceResult<R> initRenderResult(ActionExecuteResult actionResult) {
        ResourceResult<R> renderResult = new ResourceResult<>();
        renderResult.setBackUp(false);
        renderResult.setPosCode(actionResult.getResourceConfig().getCode());
        renderResult.setJumpUrl(actionResult.getStrategyConfig().getJumpUrl());
        renderResult.setJumpType(actionResult.getStrategyConfig().getJumpType());
        renderResult.setActivityCode(actionResult.getStrategyConfig().getActivityCode());
        renderResult.setRotationInterval(actionResult.getStrategyConfig().getRotationInterval());
        renderResult.setGroupBackUpImage(actionResult.getStrategyConfig().getGroupBackUpImage());
        renderResult.setCouponData(actionResult.getResourceContext().getCouponData());
        return renderResult;
    }


}
