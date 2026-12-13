package com.example.cosy.code.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface CodeGroupMapper {
    List<Map<String, Object>> selectCodeGroupList(Map<String, Object> param);
}
