package com.example.gen.foo;

import org.springframework.stereotype.Service;

import com.example.gen.base.GenericServiceImpl;

@Service
public class FooServiceImpl extends GenericServiceImpl<FooVO, FooMapper> implements FooService {

    /** Override with the bound type argument as parameter (delete(FooVO) for delete(T)). */
    @Override
    public int delete(FooVO vo) {
        return mapper.softDelete(vo);
    }
}
