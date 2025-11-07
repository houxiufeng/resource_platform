package com.qunar.marketing.resource.platform.common.model;

import lombok.Data;

import java.util.List;

/**
 * 内容卡片接口返回值
 * @author xiaokai.lin
 * @date 2023/10/16 16:54
 */
@Data
public class ContentCardResp {

    /**
     * 返回状态
     */
    private Bstatus bstatus;

    /**
     * 卡片数据
     */
    private CardData data;

    @Data
    public static class Bstatus {

        /**
         * 状态码
         */
        private Integer code;

        /**
         * 描述
         */
        private String des;
    }

    @Data
    public static class CardData {

        /**
         * 卡片列表
         */
        private List<CardItem> cardItemList;
    }

    @Data
    public static class CardItem {

        /**
         * 卡片标题
         */
        private String title;

        /**
         * 卡片图片地址
         */
        private String imgUrl;

        /**
         * 卡片图片地址（新）
         */
        private String cardImgUrl;

        /**
         * 卡片跳转地址
         */
        private String scheme;

        /**
         * top标志图片地址
         */
        private String topLogoImgUrl;

        /**
         * 城市
         */
        private String city;

        /**
         * 榜单名
         */
        private String rankingListName;

        /**
         * 色值
         */
        private String imageColor;

        /**
         * 色值(新)
         */
        private String cardImgColor;
    }
}
