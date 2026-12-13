package com.example.cosy.cocm.find.service;

import java.util.List;
import java.util.Map;

public interface FindService {
    List<Map<String, Object>> selectDeptList(Map<String, Object> param);
    List<Map<String, Object>> selectUserList(Map<String, Object> param);
}
