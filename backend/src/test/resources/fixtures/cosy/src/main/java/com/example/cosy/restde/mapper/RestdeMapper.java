package com.example.cosy.restde.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface RestdeMapper {
    List<Map<String, Object>> selectRestdeList(Map<String, Object> param);
    List<Map<String, Object>> selectRestde(Map<String, Object> param);
    List<Map<String, Object>> insertRestde(Map<String, Object> param);
}
