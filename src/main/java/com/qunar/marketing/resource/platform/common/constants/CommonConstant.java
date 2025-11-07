package com.qunar.marketing.resource.platform.common.constants;


import com.google.common.base.Joiner;
import com.google.common.base.Splitter;

/**
 * 公共常量
 *
 * @author xiaokai.lin
 * @date 2023/11/14 17:39
 */
public class CommonConstant {

    public static final String APP_CODE = "mkt_resource_platform";

    public static final String SPLIT_SEMICOLON = ";";

    public static final String SPLIT_COMMA = ",";

    public static final Splitter SPLITTER_COMMA = Splitter.on(SPLIT_COMMA);

    public static final Splitter SPLITTER_SEMICOLON = Splitter.on(SPLIT_SEMICOLON);

    public static final Splitter SPLITTER_DOT = Splitter.on(".");

    public static final String APPLET_COUPON_CENTER = "appletCouponCenter";

    public static final String URL_SUFFIX = "&type=navibar-none";

    public static final String URL_HY = "hy?url=";

    public static final String ZHE = "折";

    public static final String CPARAM = "cparam";

    public static final String BPARAM = "bparam";

    public static final String MATERIAL_NAME = "materialName";

    public static final String RULE_NAME_PREFIX = "gobrs_rule_";

    public static final String TRACE_TC_ROUTING_KEY = "trace-tc-routing-key";

    public static final Joiner UNDERLINE_JOINER = Joiner.on("_").skipNulls();

    public static final Joiner COMMA_JOINER = Joiner.on(SPLIT_COMMA).skipNulls();

    public static final Splitter COMMA_SPLITTER = Splitter.on(",");

    public static final Splitter SEMICOLON_SPLITTER = Splitter.on(";");

    public static final Splitter TILDE_SPLITTER = Splitter.on("~");
    public static final Splitter PERIOD_SPLITTER = Splitter.on(".");

    public static final int NUM_ZERO = 0;

    public static final int NUM_ONE = 1;

    public static final int NUM_TWO = 2;


    public static final String YES = "Y";

    public static final String USER_NAME = "userName";

    public static final String LOOP_COUNT_KEY = "loop_count_key_%s_%s";

    public static final String DOUBLE_VERTICAL_LINE = "\\|\\|";

    public static final String APPLET_DEFAULT_VERSION = "1.1.1";

    public static final String APPLET_PLATFORM = "mp";
    public static final String IOS_PLATFORM = "ios";
    public static final String ADR_PLATFORM = "llama";

    public static final String APP_PID_FLAG = "10010";
    public static final String APPLET_PID_FLAG = "g2105";

    public static final String IOS_VID_PREFIX = "80";

    public static final String ADR_VID_PREFIX = "60";

    public static final String HARMONY_VID_PREFIX = "50";

    public static final String SHOW_TIME_CONFIG = "showTimeConfig";

    public static final String ALL = "all";

    public static final String IN_OPERATOR = "in";
    public static final String NOT_IN_OPERATOR = "not in";

    public static final String RIGHT_ARROW = "->";
}
