package com.example.cosy.auth.service;

import java.util.List;
import java.util.Map;

public interface AuthUserService {
    List<Map<String, Object>> selectList(Map<String, Object> param);
}
