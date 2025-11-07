package com.qunar.marketing.resource.platform.common.model;

import lombok.Data;

/**
 * 员工信息返回值
 */
@Data
public class EmployeeInfoResp {

    /**
     * 状态码
     */
    private Integer status;

    /**
     * 异常提示
     */
    private String message;

    /**
     * 员工数据
     */
    private EmplInfo data;

    @Data
    public static class EmplInfo {

        public static final String QUIT = "离职";

        /**
         * 离职/在职
         */
        private String hrStatus;

        /**
         * 直接主管qtId
         */
        private String supervisorRtxAccount;
    }
}
