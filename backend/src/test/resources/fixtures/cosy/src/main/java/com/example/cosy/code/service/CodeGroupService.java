package com.example.cosy.code.service;

import java.util.List;
import java.util.Map;

public interface CodeGroupService {
    List<Map<String, Object>> selectList(Map<String, Object> param);
}
