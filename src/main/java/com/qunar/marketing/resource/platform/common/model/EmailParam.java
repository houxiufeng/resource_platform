package com.qunar.marketing.resource.platform.common.model;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 发邮件参数
 * @author xiaokai.lin
 * @date 2024/1/17 16:45
 */
@Data
@Builder
public class EmailParam {

    /**
     * 邮件主题
     */
    private String subject;

    /**
     * 邮件内容
     */
    private String content;

    /**
     * 收件人邮箱
     */
    private List<String> toEmails;

    /**
     * 抄送人邮箱
     */
    private List<String> ccEmails;
}
