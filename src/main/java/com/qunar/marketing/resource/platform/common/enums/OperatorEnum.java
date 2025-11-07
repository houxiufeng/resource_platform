package com.qunar.marketing.resource.platform.common.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 操作符枚举
 *
 * @author wjs 2025/1/23
 */
@Getter
@AllArgsConstructor
public enum OperatorEnum {

    EQUALS("equals", "==") {
        @Override
        public boolean compareVal(Object o1, Object o2) {
            if (o1 == null || o2 == null) {
                return o1 == o2;
            }
            if (o1 instanceof Integer && o2 instanceof Integer) {
                return ((Integer) o1).equals((Integer) o2);
            }
            return o1.toString().equals(o2.toString());
        }
    },

    LESS("less", "<") {
        @Override
        public boolean compareVal(Object o1, Object o2) {
            if (o1 instanceof Integer && o2 instanceof Integer) {
                return (Integer) o1 < (Integer) o2;
            }
            return o1.toString().compareTo(o2.toString()) < 0;
        }
    },

    GREATER("greater", ">") {
        @Override
        public boolean compareVal(Object o1, Object o2) {
            if (o1 instanceof Integer && o2 instanceof Integer) {
                return (Integer) o1 > (Integer) o2;
            }
            return o1.toString().compareTo(o2.toString()) > 0;
        }
    },

    LESS_EQUALS("lessEquals", "<=") {
        @Override
        public boolean compareVal(Object o1, Object o2) {
            if (o1 instanceof Integer && o2 instanceof Integer) {
                return (Integer) o1 <= (Integer) o2;
            }
            return o1.toString().compareTo(o2.toString()) <= 0;
        }
    },

    GREATER_EQUALS("greaterEquals", ">=") {
        @Override
        public boolean compareVal(Object o1, Object o2) {
            if (o1 instanceof Integer && o2 instanceof Integer) {
                return (Integer) o1 >= (Integer) o2;
            }
            return o1.toString().compareTo(o2.toString()) >= 0;
        }
    },

    NOT_EQUALS("notEquals", "!=") {
        @Override
        public boolean compareVal(Object o1, Object o2) {
            if (o1 == null || o2 == null) {
                return o1 != o2;
            }
            if (o1 instanceof Integer && o2 instanceof Integer) {
                return !((Integer) o1).equals((Integer) o2);
            }
            return !o1.toString().equals(o2.toString());
        }
    };

    /**
     * 标识
     */
    private final String code;
    /**
     * 符号
     */
    private final String symbol;

    public static final OperatorEnum[] VALUES = OperatorEnum.values();

    public static OperatorEnum getByCode(String code) {
        for (OperatorEnum value : VALUES) {
            if (value.getCode().equals(code)) {
                return value;
            }
        }
        return null;
    }

    public static String getSymbolByCode(String code) {
        for (OperatorEnum value : VALUES) {
            if (value.getCode().equals(code)) {
                return value.getSymbol();
            }
        }
        return "";
    }

    /**
     * 比较两个值
     *
     * @param o1 用户得到的参数
     * @param o2 配置的值
     * @return 比较结果
     * @throws IllegalArgumentException 如果类型不支持
     */
    public abstract boolean compareVal(Object o1, Object o2);
}
