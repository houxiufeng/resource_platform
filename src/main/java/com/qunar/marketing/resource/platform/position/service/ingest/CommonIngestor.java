package com.qunar.marketing.resource.platform.position.service.ingest;

import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import com.qunar.flight.qmonitor.QMonitor;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.position.engine.vo.PositionStrategyContext;
import com.qunar.marketing.resource.platform.position.model.RemoteServiceInfo;
import com.qunar.marketing.resource.platform.position.model.Rule;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@Slf4j
public class CommonIngestor implements Ingestor<String, String>{
    @Override
    public String ingestData(String source, String destination, PositionStrategyContext strategyContext, RemoteServiceInfo remoteServiceInfo) {
        if (StringUtils.isBlank(source)) {
            return null;
        }
        List<Rule> rules = JsonUtils.fromJson(remoteServiceInfo.getRule(), JsonUtils.buildCollectionType(List.class, Rule.class));
        if (CollectionUtils.isEmpty(rules)) {
            return destination;
        }
        Map<String, List<Rule>> ruleMap = rules.stream().collect(Collectors.groupingBy(Rule::getName));
        JSONArray jr = JSONObject.parseArray(destination);
        if (StringUtils.isBlank(destination)) {
            jr = new JSONArray();
            jr.add(new JSONObject());
        }
        try {
            DocumentContext parse = JsonPath.parse(source);
            for (int i = 0; i < jr.size(); i++) {
                JSONObject jsonObject = jr.getJSONObject(i);
                ruleMap.forEach((k, v) -> {
                    for (Rule rule : v) {
                        String rawValue = Optional.ofNullable(jsonObject.getString(k)).orElse("");
                        if (StringUtils.isBlank(rule.getFrom())) {//如果没有指定来源，那么就直接给目标字段赋值rule.getTo()
                            jsonObject.put(k, rule.getTo());
                            continue;
                        }
                        String newValue = parse.read(rule.getFrom(), String.class);
                        if (StringUtils.isBlank(rule.getTo())) {//如果没有指定替换谁，那么就全部替换
                            jsonObject.put(k, newValue);
                        } else if (rule.getTo().matches("#<<\\d+>>")) {//如果指定了替换谁，那么就替换指定位置) {
                            jsonObject.put(k, rawValue.replaceFirst(rule.getTo(), newValue));
                        } else {//正则表达式
                            Pattern pattern = Pattern.compile(rule.getTo());
                            Matcher matcher = pattern.matcher(rawValue);
                            if (matcher.find()) {
                                String shouldReplaceValue = matcher.group(1);
                                jsonObject.put(k, rawValue.replaceFirst(shouldReplaceValue, newValue));
                            }
                        }
                    }
                });
            }
            return jr.toString();
        } catch (Exception e) {
            log.error("jsonpath_parse_error", e);
            QMonitor.recordOne("jsonpath_parse_error");
        }
        return null;
    }
}
