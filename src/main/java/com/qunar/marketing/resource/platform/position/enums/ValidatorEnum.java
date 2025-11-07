package com.qunar.marketing.resource.platform.position.enums;

import com.alibaba.fastjson.JSONObject;
import com.qunar.market.util.JsonUtils;
import com.qunar.marketing.resource.platform.common.util.CommonUtils;
import com.qunar.marketing.resource.platform.position.model.TimePeriodContent;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.Pair;

import java.util.Arrays;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Getter
@AllArgsConstructor
public enum ValidatorEnum {

    HTTP("http","http链接") {
        @Override
        public Pair<Boolean, String> check(String text) {
            //空或者通配符认为通过
            if (StringUtils.isBlank(text) || "#".equals(text.trim())) {
                return Pair.of(true, "");
            }
            Matcher mat = PATTERN.matcher(text);
            return Pair.of(mat.matches(), HTTP.des + "格式不对");
        }
    },

    IMAGE("image","图片链接") {
        @Override
        public Pair<Boolean, String> check(String text) {
            //空或者通配符认为通过
            if (StringUtils.isBlank(text) || "#".equals(text.trim())) {
                return Pair.of(true, "");
            }
            if (!HTTP.check(text).getLeft()) {
                return Pair.of(false, HTTP.des + "格式不对");
            }

            return Pair.of(CommonUtils.checkExist(text, null), IMAGE.des + "不可访问");
        }
    },

    LOTTIE("lottie","lottie链接") {
        @Override
        public Pair<Boolean, String> check(String text) {
            //空或者通配符认为通过
            if (StringUtils.isBlank(text) || "#".equals(text.trim())) {
                return Pair.of(true, "");
            }
            if (!(HTTP.check(text).getLeft() && text.endsWith(".zip"))) {
                return Pair.of(false, LOTTIE.des + "格式不对");
            }
            return Pair.of(CommonUtils.checkExist(text, null), LOTTIE.des + "不可访问");
        }
    },

    JUMP_URL("jumpUrl","跳转链接") {
        @Override
        public Pair<Boolean, String> check(String text) {
            if (StringUtils.isBlank(text) || "#".equals(text.trim())) {
                return Pair.of(true, "");
            }
            return Pair.of(ValidatorEnum.paramCheck(text), JUMP_URL.des + "不合法(含非法字符==或者&&)");
        }
    },

    SWITCH("timePeriodSwitch", "时间段控制开关") {
        @Override
        public Pair<Boolean, String> check(String text) {
            TimePeriodContent timePeriodContent = JsonUtils.fromJson(text, TimePeriodContent.class);
            if (timePeriodContent == null) {
                return Pair.of(false, SWITCH.des + "后端数据转换异常");
            }
            boolean timePeriodSwitch = timePeriodContent.isTimePeriodSwitch();
            if (!timePeriodSwitch) {
                return Pair.of(true, "");
            }
            DateTypeEnum dateType = timePeriodContent.getDateType();
            if (dateType != null && !dateType.check(timePeriodContent)) {
                return Pair.of(false, SWITCH.des + "日期类型校验异常");
            }
            TimeTypeEnum timeType = timePeriodContent.getTimeType();
            if (timeType != null && !timeType.check(timePeriodContent)) {
                return Pair.of(false, SWITCH.des + "日期类型校验异常");
            }
            return Pair.of(true, "");
        }
    };

    private final String code;

    private final String des;

    public abstract Pair<Boolean, String> check(String text);

    private static final Pattern PATTERN = Pattern.compile("https?:\\/\\/.*");

    private static boolean paramCheck(String text) {
        return !text.contains("==") && !text.contains("&&");
    }

    public static ValidatorEnum getEnumByCode(String code) {
        return Arrays.stream(ValidatorEnum.values()).filter(s -> s.getCode().equals(code)).findFirst().orElse(null);
    }

    public static Pair<Boolean, String> checkData(JSONObject jsonObject, String name, String validate) {
        // 获取枚举
        ValidatorEnum validatorEnum = getEnumByCode(validate);
        if (validatorEnum == null) {
            return Pair.of(false, "未定义验证规则");
        }
        // 数据转换
        String data;
        if (validatorEnum == ValidatorEnum.SWITCH) {
            data = JsonUtils.getJsonByJSON(jsonObject, name);
        } else {
            data = JsonUtils.getStringByJSON(jsonObject, name);
        }
        // 数据校验
        if (data == null) {
            return Pair.of(true, "");
        }
        return validatorEnum.check(data);
    }
}
