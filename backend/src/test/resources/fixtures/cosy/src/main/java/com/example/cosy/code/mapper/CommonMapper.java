package com.example.cosy.code.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CommonMapper {
    List<Map<String, Object>> selectCommonCode(Map<String, Object> param);
}
