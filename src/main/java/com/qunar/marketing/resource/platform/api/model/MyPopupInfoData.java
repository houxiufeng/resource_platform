package com.qunar.marketing.resource.platform.api.model;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * @Author zichengc.li
 * @Date 2024/12/10 15:26
 * @Description
 */
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class MyPopupInfoData<T> extends BaseDataVO {

    private T floatInfo;

    private T popInfo;

}
