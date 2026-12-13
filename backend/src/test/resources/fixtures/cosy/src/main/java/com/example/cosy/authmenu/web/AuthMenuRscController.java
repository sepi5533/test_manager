package com.example.cosy.authmenu.web;

import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import lombok.RequiredArgsConstructor;
import com.example.cosy.authmenu.service.AuthMenuRscService;

@RestController
@RequiredArgsConstructor
@RequestMapping("/cosy/authmenursc")
public class AuthMenuRscController {

    private final AuthMenuRscService authMenuRscService;

    @PostMapping("/selectList.do")
    public List<Map<String, Object>> selectList(@RequestParam Map<String, Object> param) {
        return authMenuRscService.selectList(param);
    }
}
