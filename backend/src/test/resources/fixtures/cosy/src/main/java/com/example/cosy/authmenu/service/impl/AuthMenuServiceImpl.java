package com.example.cosy.authmenu.service.impl;

import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import com.example.cosy.authmenu.service.AuthMenuService;
import com.example.cosy.authmenu.mapper.AuthMenuMapper;
import com.example.cosy.authmenu.mapper.AuthMenuRscMapper;

@Service
@RequiredArgsConstructor
public class AuthMenuServiceImpl implements AuthMenuService {

    private final AuthMenuMapper authMenuMapper;
    private final AuthMenuRscMapper authMenuRscMapper;

    @Override
    public List<Map<String, Object>> selectList(Map<String, Object> param) {
        authMenuMapper.selectAuthMenuList(param);
        return authMenuRscMapper.selectAuthMenuRscList(param);
    }
}
