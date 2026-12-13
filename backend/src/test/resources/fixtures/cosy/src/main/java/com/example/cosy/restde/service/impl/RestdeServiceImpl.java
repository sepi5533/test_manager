package com.example.cosy.restde.service.impl;

import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import lombok.RequiredArgsConstructor;
import com.example.cosy.restde.service.RestdeService;
import com.example.cosy.restde.mapper.RestdeMapper;

@Service
@RequiredArgsConstructor
public class RestdeServiceImpl implements RestdeService {

    private final RestdeMapper restdeMapper;

    @Override
    public List<Map<String, Object>> selectList(Map<String, Object> param) {
        return restdeMapper.selectRestdeList(param);
    }

    @Override
    public List<Map<String, Object>> select(Map<String, Object> param) {
        return restdeMapper.selectRestde(param);
    }

    @Override
    public List<Map<String, Object>> save(Map<String, Object> param) {
        return restdeMapper.insertRestde(param);
    }
}
