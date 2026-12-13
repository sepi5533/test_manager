package com.example.cosy.auth.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AuthUserMapper {
    List<Map<String, Object>> selectAuthUserList(Map<String, Object> param);
}
