package com.qunar.marketing.resource.platform.position.engine.vo.yaoka;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LeftCardVO {
    private String bgUrl;
    private List<BaseOperationVO> itemList;
}
