package com.example.cosy.code.service.impl;

import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import com.example.cosy.code.service.CodeService;
import com.example.cosy.code.mapper.CodeMapper;
import com.example.cosy.code.mapper.CommonMapper;

@Service
@RequiredArgsConstructor
public class CodeServiceImpl implements CodeService {

    private final CodeMapper codeMapper;
    private final CommonMapper commonMapper;

    @Override
    public List<Map<String, Object>> selectList(Map<String, Object> param) {
        codeMapper.selectCodeList(param);
        return commonMapper.selectCommonCode(param);
    }
}
