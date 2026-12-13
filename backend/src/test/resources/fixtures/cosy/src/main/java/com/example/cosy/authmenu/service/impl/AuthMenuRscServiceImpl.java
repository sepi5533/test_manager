package com.example.cosy.authmenu.service.impl;

import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import com.example.cosy.authmenu.service.AuthMenuRscService;
import com.example.cosy.authmenu.mapper.AuthMenuRscMapper;

@Service
@RequiredArgsConstructor
public class AuthMenuRscServiceImpl implements AuthMenuRscService {

    private final AuthMenuRscMapper authMenuRscMapper;

    @Override
    public List<Map<String, Object>> selectList(Map<String, Object> param) {
        return authMenuRscMapper.selectAuthMenuRscList(param);
    }
}
