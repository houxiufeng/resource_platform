package com.qunar.marketing.resource.platform.manager.model.option;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @Author zichengc.li
 * @Date 2025/1/3 15:02
 * @Description
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OptionModel {

    private String title;

    private boolean selectable;

    private List<LabelModel> children;
}
