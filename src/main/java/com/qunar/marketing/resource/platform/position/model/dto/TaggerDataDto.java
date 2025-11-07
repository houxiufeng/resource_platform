package com.qunar.marketing.resource.platform.position.model.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
public class TaggerDataDto {
    /**
     * 需求阶段
     */
    private List<String> requirementPhase;
    /**
     * 意图业务线
     */
    private List<IntentBusiness> intentBusiness;
    /**
     * 意图业务线
     */
    private IntentionBiz intentionBiz;
    /**
     * 生命周期
     */
    private List<LifeCycle> lifeCycle;
    /**
     * 场景
     */
    private Scene scene;

    /**
     * 价格敏感度
     */
    private PriceSensitivity priceSensitivity;

    @Data
    public static class IntentBusiness {
        /**
         * 国内酒店等业务
         */
        private String biz;
        private List<String> values;
    }


    @Data
    public static class LifeCycle {
        /**
         * 平台用户生命周期
         */
        private String type;
        private List<String> values;
    }


    @Data
    public static class Scene {

        /**
         * 场景类型 同城/异地
         */
        private String sceneType;
        /**
         * 场景二级分类 通勤/返乡/差旅等
         */
        private String sceneSubType;

        /**
         * 用户分类 亲子游/周边游
         */
        private String userType;

    }

    @Data
    public static class PriceSensitivity {
        /**
         * 机票敏感度1-10级
         */
        private Integer flight;
        /**
         * 酒店敏感度1-10级
         */
        private Integer hotel;
        /**
         * 火车票敏感度1-10级
         */
        private Integer train;
        /**
         * 门票敏感度1-10级
         */
        private Integer ticket;
        /**
         * 度假敏感度1-10级
         */
        private Integer travel;

    }

    @Data
    public static class IntentionBiz {
        private HotelVo hotel;

        private HotelVo iHotel;

        private FlightVo flight;

        private FlightVo iFlight;

        private TrainVo train;

        private TicketVo ticket;


        @Data
        public static class HotelVo {
            private String biz;

            private List<String> stars;
        }


        @Data
        public static class FlightVo {

            private String biz;

            /**
             * 航空公司
             */
            private String airline;

            /**
             * 舱位
             */
            private String cabinType;

            /**
             * 出行类型 单程/往返
             */
            private String travelType;

            /**
             * 航段 航段/多程
             */
            private String baySection;

            /**
             * 价位
             */
            private String price;
        }

        @Data
        public static class TrainVo {
            private String biz;
        }

        @Data
        public static class TicketVo {
            private String biz;
        }
    }
}
