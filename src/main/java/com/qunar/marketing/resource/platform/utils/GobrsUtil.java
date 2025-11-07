package com.qunar.marketing.resource.platform.utils;

public class GobrsUtil {

    public static String getPositionThreadPoolName(String positionCode) {
        return "gobrs_threadpool_pos_" + positionCode;
    }

    public static String getGroupPositionThreadPoolName(String positionCode) {
        return "gobrs_threadpool_groupPos_" + positionCode;
    }

}
