package com.example.cosy.auth.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AuthMapper {
    List<Map<String, Object>> selectAuthList(Map<String, Object> param);
    List<Map<String, Object>> selectAuth(Map<String, Object> param);
    List<Map<String, Object>> insertAuth(Map<String, Object> param);
}
