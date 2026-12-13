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
import com.example.cosy.authmenu.service.AuthMenuService;

@Controller
@RequiredArgsConstructor
@RequestMapping("/cosy/authmenu")
public class AuthMenuController {

    private final AuthMenuService authMenuService;

    @GetMapping("/listAll.do")
    public String listAll(@RequestParam Map<String, Object> param, Model model) {
        model.addAttribute("result", authMenuService.selectList(param));
        return "cosy/authmenu/AuthMenuList";
    }
}
