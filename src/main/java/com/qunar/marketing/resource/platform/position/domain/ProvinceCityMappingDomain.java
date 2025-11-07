package com.qunar.marketing.resource.platform.position.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.Table;
import java.util.Date;

/**
 * @Author huihui.yan
 * @Date 2024/10/29
 * @Description
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "province_city_mapping")
public class ProvinceCityMappingDomain {

    private Long id;


    private String province;


    private String provinceCode;

    private String city;

    private String cityCode;

    private Date createTime;
}
