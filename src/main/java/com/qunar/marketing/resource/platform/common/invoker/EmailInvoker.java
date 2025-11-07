package com.qunar.marketing.resource.platform.common.invoker;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.model.EmailParam;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.commons.mail.DefaultAuthenticator;
import org.apache.commons.mail.EmailException;
import org.apache.commons.mail.HtmlEmail;
import org.springframework.stereotype.Component;
import qunar.tc.qconfig.client.spring.QMapConfig;

import java.util.List;

/**
 * 发邮件invoker
 * @author xiaokai.lin
 * @date 2024/1/17 16:41
 */
@Slf4j
@Component
public class EmailInvoker {

    @QMapConfig(value = "invoker.properties", key = "mail_from", defaultValue = "ticketservice@qunar.com")
    private String from;

    @QMapConfig(value = "invoker.properties", key = "mail_user", defaultValue = "ticketservice@qunarservers.com")
    private String user;

    @QMapConfig(value = "invoker.properties", key = "mail_pwd", defaultValue = "qunar.741")
    private String pwd;

    @QMapConfig(value = "invoker.properties", key = "mail_hosts", defaultValue = "mta2.corp.qunar.com")
    private String hosts;

    /**
     * 发送邮件
     * @param param 参数
     * @return      true：成功
     */
    public boolean sendEmail(EmailParam param) {
        if (param == null) {
            QMonitor.recordOne("send_email_param_null");
            return false;
        }
        String paramStr = JsonUtils.toJson(param);
        try {
            HtmlEmail email = buildEmail(param);
            String result = email.send();
            QMonitor.recordOne("send_email_finish");
            log.info("send_email_finish, param:{}, result:{}", paramStr, result);
            return true;
        } catch (Exception e) {
            log.error("send_email_exception, param:{}", paramStr, e);
            QMonitor.recordOne("send_email_exception");
            return false;
        }
    }

    /**
     * 构建email对象
     * @param param           参数
     * @return                email对象
     * @throws EmailException 异常
     */
    private HtmlEmail buildEmail(EmailParam param) throws EmailException {
        // 构建参数
        HtmlEmail email = new HtmlEmail();
        email.setCharset("UTF-8");
        email.setHostName(hosts);
        email.setFrom(from);
        email.setHtmlMsg(param.getContent());
        email.setAuthenticator(new DefaultAuthenticator(this.user, this.pwd));
        // 设置收件人
        List<String> toEmails = param.getToEmails();
        if (CollectionUtils.isNotEmpty(toEmails)) {
            for (String mail : toEmails) {
                email.addTo(mail);
            }
        }
        // 设置抽送人
        List<String> ccEmails = param.getCcEmails();
        if (CollectionUtils.isNotEmpty(ccEmails)) {
            for (String mail : ccEmails) {
                email.addCc(mail);
            }
        }
        // 设置主题
        String subject = param.getSubject();
        if (StringUtils.isNotBlank(subject)) {
            email.setSubject(subject);
        }
        return email;
    }
}
