package com.qunar.marketing.resource.platform.position.model.vo;

import com.qunar.marketing.resource.platform.position.model.dto.ActivityDetailVo;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class ActivityDetailVoPageVo {

    private Long totalNum;

    private List<ActivityDetailVo> list;

    public ActivityDetailVoPageVo(Long totalNum, List<ActivityDetailVo> list) {
        this.totalNum = totalNum;
        this.list = list;
    }
}
