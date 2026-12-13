package com.example.gen.base;

import java.util.List;

public interface GenericService<T, M extends GenericMapper<T>> {
    List<T> list(T vo);

    T view(T vo);

    int delete(T vo);
}
