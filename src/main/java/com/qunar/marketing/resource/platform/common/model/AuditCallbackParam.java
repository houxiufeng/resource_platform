package com.qunar.marketing.resource.platform.common.model;

import lombok.Data;

import java.util.Map;

/**
 * @author yunhe.wei
 * {
 *     "uuid":"8addbc2b673e759c01673f3c428b0036",//唯一标识
 *     "type":"consent",//审批状态  consent:同意;reject:拒绝;approving:审批中;revoked:撤销;
 *     "approvedUser":"xing.zhou",//当前审批操作人
 *     "applyUserId":"xing.zhou",//发起人
 *     "applyUserDept":"公共技术部/技术保障中心/Isdev/内网办公系统",//发起人部门
 *     "data":{//表单数据，只传所有有值字段数据
 *         "ip":"d",
 *         "机器名":"d",
 *         "申请理由":"d",
 *         "权限":[
 *             "exist ",
 *             "all ",
 *             "workhours",
 *             "update_phone"
 *         ]
 *     }
 * }
 */
@Data
public class AuditCallbackParam {
    private String uuid;
    private String type;
    private String approvedUser;
    private String applyUserId;
    private String applyUserDept;
    private Map<String,String> data;
}
