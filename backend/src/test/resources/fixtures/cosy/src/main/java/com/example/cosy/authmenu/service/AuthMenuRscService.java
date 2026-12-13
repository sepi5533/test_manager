package com.example.cosy.authmenu.service;

import java.util.List;
import java.util.Map;

public interface AuthMenuRscService {
    List<Map<String, Object>> selectList(Map<String, Object> param);
}
