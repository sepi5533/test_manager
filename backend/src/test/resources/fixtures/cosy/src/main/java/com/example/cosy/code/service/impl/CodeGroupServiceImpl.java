package com.example.cosy.code.service.impl;

import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import com.example.cosy.code.service.CodeGroupService;
import com.example.cosy.code.mapper.CodeGroupMapper;
import com.example.cosy.code.mapper.CodeMapper;

@Service
@RequiredArgsConstructor
public class CodeGroupServiceImpl implements CodeGroupService {

    private final CodeGroupMapper codeGroupMapper;
    private final CodeMapper codeMapper;

    @Override
    public List<Map<String, Object>> selectList(Map<String, Object> param) {
        codeGroupMapper.selectCodeGroupList(param);
        return codeMapper.selectCodeList(param);
    }
}
