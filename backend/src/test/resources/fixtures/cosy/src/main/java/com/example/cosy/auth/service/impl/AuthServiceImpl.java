package com.example.cosy.auth.service.impl;

import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import com.example.cosy.auth.service.AuthService;
import com.example.cosy.auth.mapper.AuthMapper;
import com.example.cosy.auth.mapper.AuthUserMapper;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AuthMapper authMapper;
    private final AuthUserMapper authUserMapper;

    @Override
    public List<Map<String, Object>> selectList(Map<String, Object> param) {
        return authMapper.selectAuthList(param);
    }

    @Override
    public List<Map<String, Object>> select(Map<String, Object> param) {
        authMapper.selectAuth(param);
        return authUserMapper.selectAuthUserList(param);
    }

    @Override
    public List<Map<String, Object>> save(Map<String, Object> param) {
        return authMapper.insertAuth(param);
    }
}
