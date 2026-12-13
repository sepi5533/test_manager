package com.example.cosy.authmenu.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AuthMenuRscMapper {
    List<Map<String, Object>> selectAuthMenuRscList(Map<String, Object> param);
}
