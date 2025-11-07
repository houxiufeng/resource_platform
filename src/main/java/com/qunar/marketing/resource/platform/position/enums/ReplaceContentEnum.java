package com.qunar.marketing.resource.platform.position.enums;

import com.qunar.marketing.resource.platform.position.model.dto.ReplaceContentRequest;
import com.qunar.marketing.resource.platform.position.service.replace.ReplaceStrategy;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Objects;
import java.util.function.Function;

/**
 * @Author zichengc.li
 * @Date 2024/3/27 14:43
 * @Description
 */
@Getter
@AllArgsConstructor
public enum ReplaceContentEnum {


    IMAGE_URL("imageUrl", "图片Url") {
        @Override
        public Function<ReplaceContentRequest, String> function(ReplaceStrategy replaceStrategy) {
            return replaceStrategy::getImageUrl;
        }
    },
    SUB_TITLE("subTitle", "副标题") {
        @Override
        public Function<ReplaceContentRequest, String> function(ReplaceStrategy replaceStrategy) {
            return replaceStrategy::getSubTitle;
        }
    },
    MAIN_TITLE_URL("mainTitleUrl", "主标题") {
        @Override
        public Function<ReplaceContentRequest, String> function(ReplaceStrategy replaceStrategy) {
            return replaceStrategy::getMainTitleUrl;
        }
    },
    JUMP_URL("jumpUrl", "跳转url") {
        @Override
        public Function<ReplaceContentRequest, String> function(ReplaceStrategy replaceStrategy) {
            return replaceStrategy::getJumpUrl;
        }
    },
    TOP_TITLE_URL("topTitleUrl", "顶部标题url") {
        @Override
        public Function<ReplaceContentRequest, String> function(ReplaceStrategy replaceStrategy) {
            return replaceStrategy::getTopTitleUrl;
        }
    },
    HIDE_URL("hideUrl", "遮盖图url") {
        @Override
        public Function<ReplaceContentRequest, String> function(ReplaceStrategy replaceStrategy) {
            return replaceStrategy::getHideUrl;
        }
    },
    INTENTION_CITY("intentionCity", "意向城市") {
        @Override
        public Function<ReplaceContentRequest, String> function(ReplaceStrategy replaceStrategy) {
            return replaceStrategy::getIntentionCity;
        }
    },
    COPY_WRITING("copyWriting", "文案") {
        @Override
        public Function<ReplaceContentRequest, String> function(ReplaceStrategy replaceStrategy) {
            return replaceStrategy::getCopyWriting;
        }
    },
    CITY("city", "城市") {
        @Override
        public Function<ReplaceContentRequest, String> function(ReplaceStrategy replaceStrategy) {
            return replaceStrategy::getCity;
        }
    },
    IMAGE_COLOR("imageColor", "色值") {
        @Override
        public Function<ReplaceContentRequest, String> function(ReplaceStrategy replaceStrategy) {
            return replaceStrategy::getImageColor;
        }
    };


    /**
     * 字段名
     */
    private String field;

    /**
     * 描述
     */
    private String desc;

    public static final ReplaceContentEnum[] VALUES = ReplaceContentEnum.values();

    public abstract Function<ReplaceContentRequest, String> function(ReplaceStrategy replaceStrategy);


    /**
     * 根据字段和策略获取，获取此策略里面的对应执行方法的引用对象
     *
     * @param field           字段
     * @param replaceStrategy 替换策略
     * @return
     */
    public static Function<ReplaceContentRequest, String> matchFunctionByField(String field, ReplaceStrategy replaceStrategy) {
        ReplaceContentEnum replaceContentEnum = matchByField(field);
        if (Objects.isNull(replaceContentEnum)) {
            return null;
        }
        return replaceContentEnum.function(replaceStrategy);
    }


    /**
     * 根据字段获取枚举对象
     *
     * @param field
     * @return
     */
    public static ReplaceContentEnum matchByField(String field) {
        for (ReplaceContentEnum value : VALUES) {
            if (value.getField().equals(field)) {
                return value;
            }
        }
        return null;
    }


}
