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
public class OptionVo {

    /**
     * 所属页面选项
     */
    private List<Option> ownPageList;

    /**
     * 静态参数选项
     */
    private List<Option> staticKeyList;

    /**
     * 金额类型选项
     */
    private List<Option> amountTypeList;

    /**
     * 外部依赖策略选项
     */
    private List<Option> externalDependency;
    /**
     * 小程序跳转类型选项
     */
    private List<Option> appletJumpTypeList;

    /**
     * 版本控制下拉列表选项
     */
    private List<Option> versionControlList;
    /**
     * 排序列表下拉选项
     */
    private List<Option> sortTypeList;
    /**
     * 业务线下拉选项
     */
    private List<Option> businessTypeList;

    /**
     * ios版本
     */
    private List<Option> iosVersionList;

    /**
     * adr版本
     */
    private List<Option> adrVersionList;

    /**
     * applet版本
     */
    private List<Option> appletVersionList;

    /**
     * 身份选项
     */
    private List<Option> identityList;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Option {

        /**
         * key
         */
        private String value;

        /**
         * 标题
         */
        private String label;
        /**
         * 某些option值还能用来判断是否下拉，例如 StaticParamEnum
         */
        List<Option> options;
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
