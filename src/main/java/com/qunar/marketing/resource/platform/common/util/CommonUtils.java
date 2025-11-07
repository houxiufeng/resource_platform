package com.qunar.marketing.resource.platform.common.util;

import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.http.AsyncHttpUtil;
import com.qunar.marketing.resource.platform.common.config.ResourcePropertyConfig;
import com.qunar.marketing.resource.platform.engine.model.ActionContext;
import com.qunar.marketing.resource.platform.engine.model.RuleConfig;
import com.qunar.marketing.resource.platform.engine.model.RuleContext;
import com.qunar.marketing.resource.platform.position.demo.ConditionModel;
import com.qunar.mobile.mpub.utils.SchemeUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;

import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.qunar.marketing.resource.platform.common.constants.RedisConstant.RESOURCE_WHITE_USER;

@Slf4j
public class CommonUtils {
    private static final ExpressionParser PARSER = new SpelExpressionParser();

    public static boolean checkExist(String url, String monitorName) {
        if (StringUtils.isBlank(url)) {
            return false;
        }
        return "true".equals(AsyncHttpUtil.syncHead(url, StringUtils.defaultIfBlank(monitorName, "head-check"), ResourcePropertyConfig.getHeadCheckTimeout()));
    }

    public static boolean checkExist(String url, String monitorName, int timeout) {
        if (StringUtils.isBlank(url)) {
            return false;
        }
        return "true".equals(AsyncHttpUtil.syncHead(url, StringUtils.defaultIfBlank(monitorName, "head-check"), timeout));
    }

    public static String checkNotBlank(String str, String errorMessage) {
        if (StringUtils.isBlank(str)) {
            throw new IllegalArgumentException(errorMessage);
        }
        return str;
    }

    public static String checkNotBlank(String str, String errorMessage, String metrics) {
        if (StringUtils.isBlank(str)) {
            QMonitor.recordOne(metrics);
            log.error(errorMessage);
            throw new IllegalArgumentException(errorMessage);
        }
        return str;
    }

    public static<T> T checkNotNull(T obj, String errorMessage, String metrics) {
        if (null == obj) {
            QMonitor.recordOne(metrics);
            log.error(errorMessage);
            throw new IllegalArgumentException(errorMessage);
        }
        return obj;
    }

    public static<T, E extends Exception> T checkNotNull(T obj, String errorMessage, String metrics, E e) throws E {
        if (null == obj) {
            QMonitor.recordOne(metrics);
            log.error(errorMessage);
            throw e;
        }
        return obj;
    }
    /**
     * 将map转换为按照key排序后的字符串
     * @param map
     * @return
     */
    public static String mapToSortedString(Map<String, ? extends Object> map) {
        if (null == map || map.isEmpty()) {
            return "";
        }
        List<Map.Entry<String,? extends Object>> list = new ArrayList<Map.Entry<String,? extends Object>>(map.entrySet());
        //升序排序
        Collections.sort(list, (o1, o2) -> o1.getKey().compareTo(o2.getKey()));

        StringBuilder sb = new StringBuilder();
        for(Map.Entry<String,? extends Object> mapping:list){
            sb.append(mapping.getKey()).append("=").append(mapping.getValue()).append("_");
        }
        return sb.toString();
    }

    /**
     * 判断是否符合条件表达式
     *
     * @param condition 条件
     * @param conditionParam  条件map
     * @return 结果 true 代表匹配，flase代表不匹配
     */
    public static boolean matchCondition(String condition, Map<String, Object> conditionParam) {
        if (StringUtils.isEmpty(condition)) {
            return true;
        }
        EvaluationContext ctx = new StandardEvaluationContext();
        conditionParam.forEach(ctx::setVariable);
        return Boolean.TRUE.equals(PARSER.parseExpression(condition).getValue(ctx, Boolean.class));
    }

    /**
     * 支持null, 空字符串，逗号后面有多余空格等情况
     * @param str
     * @return
     */
    public static List<String> splitStr(String str) {
        return splitStr(str, ",\\s*");
    }

    public static List<String> splitStr(String str, String regex) {
        return Optional.ofNullable(str)
                .map(s -> s.trim().split(regex))
                .map(Arrays::stream)
                .orElseGet(() -> Stream.of())
                .map(String::trim)
                .collect(Collectors.toList());
    }

    public static Integer dayBetween(Date startDate, Date endDate) {
        if (startDate == null || endDate == null) {
            return null;
        }
        return (int)ChronoUnit.DAYS.between(startDate.toInstant(), endDate.toInstant());
    }

    public static String joinSchemeProtocol(String url, String vid, String pid) {
        return getSchemeProtocol(vid, pid) + url;
    }

    public static String getSchemeProtocol(String vid, String pid) {
        try {
            return SchemeUtil.getSchemeProtocol(vid, pid);
        } catch (Exception e) {
            log.error("getSchemeProtocol_error, url:{}, vid:{}, pid:{}", vid, pid, e);
        }
        return "";
    }

    public static String getWhiteUserKey(String userSeq) {
        return String.format(RESOURCE_WHITE_USER, userSeq).toLowerCase();
    }

    /**
     * 获取行为定义的参数
     * @param actionContext
     * @param configKey
     * @return
     */
    public static String getConfigParam(ActionContext actionContext, String configKey) {
        return Optional.ofNullable(actionContext.getActionContent())
                .orElse(Collections.emptyList())
                .stream()
                .filter(x -> Objects.equals(x.getConfigKey(), configKey))
                .findFirst()
                .map(ConditionModel::getValue)
                .orElse(null);
    }

    /**
     * 获取规则定义的参数
     * @param ruleConfig
     * @param configKey
     * @return
     */
    public static String getConfigParam(RuleConfig ruleConfig, String configKey) {
        return Optional.ofNullable(ruleConfig.getConditionList())
                .orElse(Collections.emptyList())
                .stream()
                .filter(x -> Objects.equals(x.getConfigKey(), configKey))
                .findFirst()
                .map(ConditionModel::getValue)
                .orElse(null);
    }

    /**
     * 获取规则定义的操作符
     * @param ruleConfig
     * @param configKey
     * @return
     */
    public static String getConfigOperator(RuleConfig ruleConfig, String configKey) {
        return Optional.ofNullable(ruleConfig.getConditionList())
                .orElse(Collections.emptyList())
                .stream()
                .filter(x -> Objects.equals(x.getConfigKey(), configKey))
                .findFirst()
                .map(ConditionModel::getOperator)
                .orElse(null);
    }
}
