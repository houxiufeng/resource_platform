package com.qunar.marketing.resource.platform.common.util;

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.qunar.flight.qmonitor.QMonitor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.json.JSONException;
import org.skyscreamer.jsonassert.FieldComparisonFailure;
import org.skyscreamer.jsonassert.JSONCompare;
import org.skyscreamer.jsonassert.JSONCompareMode;
import org.skyscreamer.jsonassert.JSONCompareResult;
import org.skyscreamer.jsonassert.comparator.CustomComparator;
import qunar.api.pojo.node.JacksonSupport;

import java.util.List;
import java.util.Map;

/**
 * @Author zichengc.li
 * @Create 2023/8/8 15:12
 * @Desc
 */
@Slf4j
public class JsonDiffUtils {


    /**
     * 比较两个对象属性的差异
     *
     * @param comparator1 比较对象1
     * @param comparator2 比较对象2
     * @param <T>
     * @return Pair<是否相同, 差异明细>
     */
    public static <T> Pair<Boolean, String> diff(T comparator1, T comparator2) {
        CustomComparator comparator = new CustomComparator(JSONCompareMode.LENIENT);
        return compare(comparator1, comparator2, comparator);
    }


    private static <T> Pair<Boolean, String> compare(T comparator1, T comparator2, CustomComparator comparator) {
        String diffContent = StringUtils.EMPTY;
        try {
            String comparatorStr1 = JacksonSupport.toJson(comparator1);
            String comparatorStr2 = JacksonSupport.toJson(comparator2);
            final JSONCompareResult jsonCompareResult = JSONCompare.compareJSON(comparatorStr1, comparatorStr2, comparator);

            // 参数值相同
            if (jsonCompareResult.passed()) {
                QMonitor.recordOne("json_compare_result_same");
                return Pair.of(true, diffContent);
            }

            // 参数值不同
            if (CollectionUtils.isNotEmpty(jsonCompareResult.getFieldFailures())) {
                diffContent = parse(jsonCompareResult.getFieldFailures());
                log.info("json_compare_result_field_failures, compareResult={}, comparator1={}, comparator2={}", diffContent, comparatorStr1, comparatorStr2);
                QMonitor.recordOne("json_compare_result_not_same", ImmutableMap.of("type", "failures"));
            }

            // 参数缺失
            if (CollectionUtils.isNotEmpty(jsonCompareResult.getFieldMissing())) {
                diffContent = JacksonSupport.toJson(jsonCompareResult.getFieldMissing());
                log.info("json_compare_result_field_missing, compareResult={}, comparator1={}, comparator2={}", diffContent, comparatorStr1, comparatorStr2);
                QMonitor.recordOne("json_compare_result_not_same", ImmutableMap.of("type", "missing"));
            }

            // 参数异常
            if (CollectionUtils.isNotEmpty(jsonCompareResult.getFieldUnexpected())) {
                diffContent = JacksonSupport.toJson(jsonCompareResult.getFieldUnexpected());
                log.info("json_compare_result_field_unexpected, compareResult={}, comparator1={}, comparator2={}", diffContent, comparatorStr1, comparatorStr2);
                QMonitor.recordOne("json_compare_result_not_same", ImmutableMap.of("type", "unexpected"));
            }
        } catch (JSONException e) {
            log.error("json_compare_process_error, comparator1={}, comparator2={}", JacksonSupport.toJson(comparator1), JacksonSupport.toJson(comparator2), e);
            QMonitor.recordOne("json_compare_process_error");
        }
        return Pair.of(false, diffContent);
    }


    private static String parse(List<FieldComparisonFailure> fieldComparisonFailures) {
        List<Map<String, String>> lists = Lists.newLinkedList();
        for (FieldComparisonFailure fieldComparisonFailure : fieldComparisonFailures) {
            Map<String, String> map = Maps.newLinkedHashMap();
            map.put("修改字段", fieldComparisonFailure.getField());
            map.put("修改前", String.valueOf(fieldComparisonFailure.getExpected()));
            map.put("修改后", String.valueOf(fieldComparisonFailure.getActual()));
            lists.add(map);
        }
        return JacksonSupport.toJson(lists);
    }

}
