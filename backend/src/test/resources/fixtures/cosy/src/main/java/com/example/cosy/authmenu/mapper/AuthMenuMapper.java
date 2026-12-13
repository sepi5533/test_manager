package com.example.cosy.authmenu.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface AuthMenuMapper {
    List<Map<String, Object>> selectAuthMenuList(Map<String, Object> param);
}
