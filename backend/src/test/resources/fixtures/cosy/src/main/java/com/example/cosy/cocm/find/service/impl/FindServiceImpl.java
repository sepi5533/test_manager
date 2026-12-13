package com.example.cosy.cocm.find.service.impl;

import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import com.example.cosy.cocm.find.service.FindService;
import com.example.cosy.cocm.find.mapper.FindMapper;

@Service
@RequiredArgsConstructor
public class FindServiceImpl implements FindService {

    private final FindMapper findMapper;

    @Override
    public List<Map<String, Object>> selectDeptList(Map<String, Object> param) {
        return findMapper.selectDeptList(param);
    }

    @Override
    public List<Map<String, Object>> selectUserList(Map<String, Object> param) {
        return findMapper.selectUserList(param);
    }
}
