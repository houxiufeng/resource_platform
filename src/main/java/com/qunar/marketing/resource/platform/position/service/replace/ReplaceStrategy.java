package com.qunar.marketing.resource.platform.position.service.replace;

import com.google.common.collect.Maps;
import com.qunar.marketing.resource.platform.position.enums.ReplaceContentEnum;
import com.qunar.marketing.resource.platform.position.model.dto.ReplaceContentRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

import static com.qunar.marketing.resource.platform.position.enums.ReplaceContentEnum.*;

/**
 * @Author zichengc.li
 * @Date 2024/3/26 10:21
 * @Description
 */
@Slf4j
public abstract class ReplaceStrategy {


    /**
     * 素材替换策略执行主流程
     *
     * @param request
     */
    public void execute(ReplaceContentRequest request) {
        Map<ReplaceContentEnum, String> replaceContentMap = Maps.newHashMap();
        request.setReplaceContentMap(replaceContentMap);

        // 如果策略需要构造多个彼此有关联的字段时，重写此方法
        log.info(this.getClass().getSimpleName() + " execute start");
        buildRelationshipField(request);
        request.getFieldList().add(IMAGE_COLOR.getField());
        request.getFieldList().add(INTENTION_CITY.getField());

        for (String field : request.getFieldList()) {
            // 获取执行方法，包括：getImageUrl()、getSubTitle()、getMainTitleUrl()、getJumpUrl()、getTopTitleUrl()等
            Function<ReplaceContentRequest, String> executeFunction = ReplaceContentEnum.matchFunctionByField(field, this);
            if (Objects.isNull(executeFunction)) {
                continue;
            }
            // 开始执行，获取需替换的字段内容
            String replaceContent = executeFunction.apply(request);
            if (StringUtils.isEmpty(replaceContent)) {
                continue;
            }
            // 将执行结果装进Map
            replaceContent = "null".equals(replaceContent) ? "" : replaceContent;
            request.getStrategyResultMap().put(field, replaceContent);
        }
    }


    /**
     * 如果策略需要构造多个彼此有关联的字段时，重写此方法
     */
    public void buildRelationshipField(ReplaceContentRequest request) {

    }


    public String getImageUrl(ReplaceContentRequest request) {
        return null;
    }


    public String getSubTitle(ReplaceContentRequest request) {
        return null;
    }


    public String getMainTitleUrl(ReplaceContentRequest request) {
        return null;
    }


    public String getJumpUrl(ReplaceContentRequest request) {
        return null;
    }


    public String getTopTitleUrl(ReplaceContentRequest request) {
        return null;
    }


    public String getHideUrl(ReplaceContentRequest request) {
        return null;
    }


    public String getImageColor(ReplaceContentRequest request) {
        return null;
    }


    public String getIntentionCity(ReplaceContentRequest request) {
        return null;
    }

    public String getCopyWriting(ReplaceContentRequest request) {
        return null;
    }

    public String getCity(ReplaceContentRequest request) {
        return null;
    }


}
