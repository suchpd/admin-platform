package com.company.admin.common.core;

import lombok.Data;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;

/**
 * 统一分页结果。
 * <p>出参固定为 {@code rows} + {@code total}，前端表格组件直接消费。</p>
 *
 * @param <T> 行数据类型
 */
@Data
public class PageResult<T> implements Serializable {

    /** 当前页数据 */
    private List<T> rows;

    /** 总记录数 */
    private long total;

    public static <T> PageResult<T> of(List<T> rows, long total) {
        PageResult<T> result = new PageResult<>();
        result.setRows(rows);
        result.setTotal(total);
        return result;
    }

    public static <T> PageResult<T> empty() {
        return of(Collections.emptyList(), 0L);
    }
}
