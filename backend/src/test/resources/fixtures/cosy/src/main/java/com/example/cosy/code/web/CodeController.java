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
import com.example.cosy.code.service.CodeService;

@Controller
@RequiredArgsConstructor
@RequestMapping("/cosy/code")
public class CodeController {

    private final CodeService codeService;

    @GetMapping("/list.do")
    public String list(@RequestParam Map<String, Object> param, Model model) {
        model.addAttribute("result", codeService.selectList(param));
        return "cosy/code/CodeList";
    }
}
