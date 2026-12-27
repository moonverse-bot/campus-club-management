package org.example.campusclubmanagement.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 图表数据项
 */
@Data
public class ChartItemVO implements Serializable {

    private String name;

    private Long value;
}
