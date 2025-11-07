package com.qunar.marketing.resource.platform.position.model.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.exception.ServiceException;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.enums.ErrorEnum;
import lombok.*;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import qunar.tc.qconfig.client.impl.QConfigTranslator;

import java.util.ArrayList;
import java.util.List;

/**
 * 可选项vo
 *
 * @author xiaokai.lin
 * @date 2024/2/19 16:51
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearchOptionVo {

    /**
     * 业务线
     */
    private List<Option> bizList;

    /**
     * 资源位code
     */
    private List<Option> resourceCodeList;

    /**
     * 资源位name
     */
    private List<Option> resourceNameList;

    /**
     * 活动code
     */
    private List<Option> activityCodeList;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Option {

        /**
         * key
         */
        private String label;

        /**
         * 标题
         */
        private String value;

    }

    @Slf4j
    public static class OptionFieldTranslator extends QConfigTranslator<List<Option>> {
        @SneakyThrows
        @Override
        public List<Option> translate(String s) {
            try {
                if (StringUtils.isBlank(s)) {
                    return null;
                }
                return JsonUtils.fromJson(s, JsonUtils.buildCollectionType(ArrayList.class, Option.class));
            } catch (Exception e) {
                log.error("OptionFieldTranslator_error, value:{}", s, e);
                QMonitor.recordOne("OptionFieldTranslator_error");
                throw new ServiceException(ErrorEnum.STATIC_PARAM_OPTION_ERROR.getCode(), ErrorEnum.STATIC_PARAM_OPTION_ERROR.getMessage());
            }

        }
    }
}
