package com.example.gen.foo;

import org.apache.ibatis.annotations.Mapper;

import com.example.gen.base.GenericMapper;

@Mapper
public interface FooMapper extends GenericMapper<FooVO> {
    int countAll();

    int softDelete(FooVO vo);
}
