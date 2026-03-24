package com.traffic.common.api;

import com.baomidou.mybatisplus.core.metadata.IPage;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PageResponse<T> {

    private List<T> records;
    private long total;
    private long current;
    private long size;

    public static <T> PageResponse<T> of(IPage<?> page, List<T> records) {
        return new PageResponse<>(records, page.getTotal(), page.getCurrent(), page.getSize());
    }
}
