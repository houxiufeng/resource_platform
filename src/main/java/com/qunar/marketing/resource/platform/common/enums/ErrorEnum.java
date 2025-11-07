package com.qunar.marketing.resource.platform.common.enums;

/**
 * 异常枚举
 *
 * @author xiaokai.lin
 */
public enum ErrorEnum {

    USER_NO_LOGIN(-4, "用户未登入"),

    PARAM_ERROR(90000, "参数错误"),
    GRANT_COUPON_ERROR(90003, "发券异常"),
    SCHEMA_NOT_EXIST(90008, "数据模型未定义"),
    SCHEMA_DEFINE_ERROR(90009, "数据模型定义错误"),
    STATIC_PARAM_STRATEGY_ERROR(90010, "静态字段策略定义错误"),
    STATIC_PARAM_OPTION_ERROR(90011, "静态字段策略选项定义错误"),
    REMOTE_SERVICE_CONFIG_ERROR(90012, "远程服务信息定义错误"),
    REMOTE_SERVICE_JSON_FIELD_CONFIG_ERROR(90013, "远程服务信息json字段定义错误"),
    INVOKER_CONFIG_PARSE_INVOKER_ERROR(90014, "invoker解析处理器配置错误"),
    INVOKER_HANDLER_NOT_EXIST(90015, "invoker处理器不存在"),

    REPEAT_OPERATION(30001, "重复操作"),
    DUBBO_INVOKER_ERROR(10006, "DUBBO接口错误"),
    GET_ACTIVITY_STATUS_ERROR(10011, "获取活动状态错误"),
    GET_AUDIT_TASK_FAILED_BY_FLOW_ID(10013, "通过审核流水号查询活动失败"),
    ACTIVITY_CODE_EXISTS(10014, "活动编码已存在"),
    UPDATE_FAILED(10015, "更新失败"),
    AUDIT_TASK_STATUS_NOT_CORRECT(10016, "审核任务状态不正确"),
    UPDATE_STATUS_NOT_CORRECT(10018, "修改活动状态时，活动状态不对"),
    CAN_NOT_OFFLINE(10019, "不能下线活动"),
    START_FLOW_ORDER_ERROR(10020, "提交审批系统失败"),
    ACTIVITY_FLOW_ID_IS_NULL(10021, "审批中的活动ID为空"),
    AUDIT_STATUS_NOT_CORRECT(10022, "审核状态不正确"),
    GET_ONLINE_ACTIVITY_NULL(10024, "获取线上活动失败"),
    GET_RESOURCE_NULL(10025, "获取资源位信息失败"),
    ACTIVITY_NOT_DRAFT_STATUS(10026, "活动状态当前非草稿状态"),
    ACTIVITY_NOT_EXIST(10027, "活动不存在"),
    CALLBACK_AUDIT_STATUS_ERROR(10028, "审核回调获取审核状态错误"),

    USER_NOT_PERMIT(70001, "该用户没有权限"),
    RESOURCE_NOT_EXIST(70002, "资源位不存在"),
    GROUP_CODES_ONLY_ADD(70003, "资源位code只能新增"),
    DISPLAY_TYPE_ONLY_ADD(70004, "展示形态只能新增"),
    CONTENT_TYPE_ONLY_ADD(70005, "内容类型只能新增"),
    RESOURCE_NOT_HAVE_BACKUP(70006, "资源位%s没配置兜底"),
    GROUP_NOT_ALLOW_UPDATE(70007, "资源位组开关不允许修改"),
    BACKUP_NOT_ALLOW_CLOSE(70008, "兜底已开不可关闭"),
    IMAGE_OR_CODES_NOT_BLANK(70009, "资源组背景图背景图或包含的资源位code不可为空"),
    BACKUP_CONTENT_NOT_BLANK(70010, "兜底配置不能为空"),
    RESOURCE_CODE_EXITS(70011, "资源位code已存在"),
    RESOURCE_CODE_NOT_EXITS(70012, "资源位信息不存在"),
    ACTIVITY_CONTENT_STRATEGY_CONFIG_ERROR(70013, "内容信息填写有误"),
    ACTIVITY_STATUS_ONLINE(70014, "活动已是在线状态"),
    ACTIVITY_STATUS_ONLINE_STATUS_CHECK_ERROR(70015, "活动状态不是离线或者灰度中状态"),
    ACTIVITY_STATUS_ONLINE_ONLINE_ACTIVITIES_COUNT_CHECK_ERROR(70016, "当前在线的活动数量大于1个"),
    ACTIVITY_STATUS_NOT_ONLINE_ERROR(70017, "活动状态非在线状态"),
    ACTIVITY_STATUS_ALREADY_OFFLINE(70018, "活动已是离线状态"),
    ACTIVITY_STATUS_ROLLBACK_STATUS_CHECK_ERROR(70020, "活动状态不是离线状态"),
    ACTIVITY_SUBMIT_ERROR(70021, "活动提交失败,详情:"),
    POSITION_STRATEGY_NOT_PASS(70022, "资源位策略执行未通过"),
    EXITS_DRAFT_VERSION(70022, "存在未上线的版本"),
    ACTIVITY_CREATE_ERROR(70026, "活动创建失败"),
    POSITION_STRATEGY_CONDITION_ERROR(70024, "获取资源位策略条件失败"),

    SYS_INIT_ERROR(70022, "系统初始化失败"),
    POSITION_ACTIVITY_ROLLBACK_FAIL(70023, "活动回滚失败"),
    POSITION_ACTIVITY_NAME_INVALID(70025, "活动编码不合法，仅仅允许输入英文与数字"),
    PV_COUNT_EXCEED_LIMIT(70026, "PV次数超过上限"),
    FREQUENCY_COUNT_EXCEED_LIMIT(70027, "频次超过上限"),
    PV_OR_FREQUENCY_INVALID(70028, "PV或频次为空"),
    PROTOCOL_CONVERSION_ENUM_NULL(70029, "资源位协议转化枚举获取为空"),
    PROTOCOL_CONVERSION_SERVICE_NULL(70030, "资源位协议转化实现类获取为空"),
    RESOURCE_GROUP_ONE_OF_GET_NULL(70031, "资源位组中其中一个资源位获取失败"),
    SAVE_WHITE_USER_ERROR(70032, "白名单添加异常，请联系开发"),
    SAVE_WHITE_USER_TIMEOUT(70033, "白名单添加超时，请重试"),
    NOT_GET_OPERATOR_INFO(70034, "未获取到操作者uid/openId，请联系开发"),
    POPUP_PV_EXCEED_LIMIT(70035, "登录弹窗pv次数超过上限"),
    RESOURCE_EXIST_GRAY_ONLINE_ACTIVITY(70036, "资源位存在在线或者灰度中的活动"),
    MATERIAL_NAME_EXIST(70037, "素材名字重复"),
    FILE_NAME_INVALID(70038, "文件名字不合法"),
    FILE_UPLOAD_FAIL(70039, "文件上传失败"),
    FILE_SIZE_EXCEED(70040, "文件大小超过限制"),
    ACTIVITY_HISTORY_CAN_NOT_DELETE(70041, "活动版本不能删除"),
    LAST_MODIFIER_NOT_PERMIT(70042, "上次修改人没有权限"),
    EFFECTIVE_RESOURCE_GROUP(70043, "存在有效资源位组"),
    MYSQL_OPERATE_ERROR(70044, "数据库操作异常，请重试或联系开发"),
    NOT_AUDIT_SUBMIT(70045, "非提交审批的运营，没用权限撤销，请联系提交审批的运营"),
    REVOKE_AUDIT_FAILED(70046, "撤销审批失败，请联系开发"),
    RESOURCE_GROUP_QUOTE(70047, "被资源位组引用，不可删除"),
    AT_LEAST_TWO_USER(70048, "最少需要两个负责人"),
    USER_ID_EMPTY(70049, "用户id为空"),
    BUSINESS_SOURCE_NOT_EQUAL(70050, "业务来源不相等"),
    REPEAT_PRIORITY(70049, "此优先级已经被其他活动占用，请修改后保存"),
    ADJUST_PRIORITY_NOT_MEET_CONDITION(70050, "不满足调整权限条件"),
    NOT_NEED_ADJUST_PRIORITY(70051, "无需调整优先级"),
    NOT_FIND_REQUEST_URL(70052, "没有找到对应接口，请联系开发"),
    ACTIVITY_INFO_UPDATE_FAILED(70053, "活动信息更新失败，请联系开发"),
    ACTIVITY_TIME_UPDATE_FAILED(70054, "活动时间更新失败，请联系开发"),

    DEFAULT_ACTIVITY_IS_EXIST(70052, "资源位已存在兜底活动"),

    NO_AUTHORITY_CREATE_DEFAULT_ACTIVITY(70053, "请联系资源位管理员创建兜底活动"),

    NO_AUTHORITY_UPDATE_DEFAULT_ACTIVITY(70053, "请联系资源位管理员修改兜底活动"),

    NOT_WITHIN_MATERIAL_DISPLAY_RANGE(70054, "未在素材展示时间段内"),

    PARAM_VALID_ERROR(-10, "参数校验未通过"),
    SYSTEM_ERROR(-20, "系统出现异常"),

    ;

    private final int code;

    private final String message;

    ErrorEnum(int code, String message) {
        this.code = code;
        this.message = message;
    }

    public int getCode() {
        return this.code;
    }

    public String getMessage() {
        return this.message;
    }
}
