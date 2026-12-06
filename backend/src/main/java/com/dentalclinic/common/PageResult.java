package com.dentalclinic.common;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.data.domain.Page;

// Một trang kết quả; page đếm từ 1 để khớp với giao diện
@Getter
@AllArgsConstructor
public class PageResult<T> {
    private final List<T> items;
    private final int page;
    private final int size;
    private final long totalElements;
    private final int totalPages;

    public static <T> PageResult<T> of(Page<?> source, List<T> items) {
        return new PageResult<>(items, source.getNumber() + 1, source.getSize(), source.getTotalElements(),
                source.getTotalPages());
    }
}
