package com.example.cosy.auth.web;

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
import com.example.cosy.auth.service.AuthService;
import com.example.cosy.auth.service.AuthUserService;

@Controller
@RequiredArgsConstructor
@RequestMapping("/cosy/auth")
public class AuthController {

    private final AuthService authService;
    private final AuthUserService authUserService;

    @GetMapping("/list.do")
    public String list(@RequestParam Map<String, Object> param, Model model) {
        model.addAttribute("result", authService.selectList(param));
        return "cosy/auth/AuthList";
    }

    @GetMapping("/regist.do")
    public String regist(@RequestParam Map<String, Object> param, Model model) {
        return "cosy/auth/AuthRegist";
    }

    @GetMapping("/view.do")
    public String view(@RequestParam Map<String, Object> param, Model model) {
        model.addAttribute("result", authService.select(param));
        return "cosy/auth/AuthView";
    }

    @PostMapping("/save.do")
    @ResponseBody
    public List<Map<String, Object>> save(@RequestParam Map<String, Object> param) {
        return authService.save(param);
    }

    @PostMapping("/selectUserList.do")
    @ResponseBody
    public List<Map<String, Object>> selectUserList(@RequestParam Map<String, Object> param) {
        return authUserService.selectList(param);
    }
}
