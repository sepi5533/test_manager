package com.example.cosy.restde.service;

import java.util.List;
import java.util.Map;

public interface RestdeService {
    List<Map<String, Object>> selectList(Map<String, Object> param);
    List<Map<String, Object>> select(Map<String, Object> param);
    List<Map<String, Object>> save(Map<String, Object> param);
}
