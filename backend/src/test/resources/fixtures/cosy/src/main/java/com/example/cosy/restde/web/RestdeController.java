package com.example.cosy.restde.web;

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
import com.example.cosy.restde.service.RestdeService;

@Controller
@RequiredArgsConstructor
@RequestMapping("/cosy/restde")
public class RestdeController {

    private final RestdeService restdeService;

    @GetMapping("/list.do")
    public String list(@RequestParam Map<String, Object> param, Model model) {
        model.addAttribute("result", restdeService.selectList(param));
        return "cosy/restde/RestdeList";
    }

    @GetMapping("/regist.do")
    public String regist(@RequestParam Map<String, Object> param, Model model) {
        return "cosy/restde/RestdeRegist";
    }

    @GetMapping("/view.do")
    public String view(@RequestParam Map<String, Object> param, Model model) {
        model.addAttribute("result", restdeService.select(param));
        return "cosy/restde/RestdeView";
    }

    @PostMapping("/save.do")
    @ResponseBody
    public List<Map<String, Object>> save(@RequestParam Map<String, Object> param) {
        return restdeService.save(param);
    }
}
