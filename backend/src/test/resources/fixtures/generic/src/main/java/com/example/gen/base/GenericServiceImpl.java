package com.example.gen.base;

import java.util.List;

public class GenericServiceImpl<T, M extends GenericMapper<T>> implements GenericService<T, M> {

    protected M mapper;

    public List<T> list(T vo) {
        return mapper.list(vo);
    }

    public T view(T vo) {
        return mapper.view(vo);
    }

    /** Common delete (cpms: attached files / approval); a subclass override must win over this one. */
    public int delete(T vo) {
        return mapper.delete(vo);
    }
}
