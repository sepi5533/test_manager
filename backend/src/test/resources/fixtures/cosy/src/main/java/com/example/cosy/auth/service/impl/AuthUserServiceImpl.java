package com.example.cosy.auth.service.impl;

import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import com.example.cosy.auth.service.AuthUserService;
import com.example.cosy.auth.mapper.AuthUserMapper;

@Service
@RequiredArgsConstructor
public class AuthUserServiceImpl implements AuthUserService {

    private final AuthUserMapper authUserMapper;

    @Override
    public List<Map<String, Object>> selectList(Map<String, Object> param) {
        return authUserMapper.selectAuthUserList(param);
    }
}
