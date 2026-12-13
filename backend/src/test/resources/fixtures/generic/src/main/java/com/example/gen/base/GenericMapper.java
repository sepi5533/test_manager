package com.example.gen.base;

import java.util.List;

public interface GenericMapper<T> {
    List<T> list(T vo);

    T view(T vo);

    int delete(Object vo);
}
