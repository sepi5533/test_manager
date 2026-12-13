package com.example.cosy.code.web;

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
import com.example.cosy.code.service.CodeGroupService;
import com.example.cosy.code.service.CodeService;

@Controller
@RequiredArgsConstructor
@RequestMapping("/cosy/codegroup")
public class CodeGroupController {

    private final CodeGroupService codeGroupService;
    private final CodeService codeService;

    @GetMapping("/listAll.do")
    public String listAll(@RequestParam Map<String, Object> param, Model model) {
        return "cosy/code/CodeList";
    }

    @PostMapping("/selectList.do")
    @ResponseBody
    public List<Map<String, Object>> selectList(@RequestParam Map<String, Object> param) {
        return codeGroupService.selectList(param);
    }

    @PostMapping("/selectCodeList.do")
    @ResponseBody
    public List<Map<String, Object>> selectCodeList(@RequestParam Map<String, Object> param) {
        return codeService.selectList(param);
    }
}
