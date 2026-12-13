package com.example.cosy.cocm.find.web;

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
import com.example.cosy.cocm.find.service.FindService;

@Controller
@RequiredArgsConstructor
@RequestMapping("/cocm/find")
public class FindController {

    private final FindService findService;

    @GetMapping("/deptPopup.do")
    public String deptPopup(@RequestParam Map<String, Object> param, Model model) {
        model.addAttribute("result", findService.selectDeptList(param));
        return "cocm/find/FindDeptPopup";
    }

    @GetMapping("/userPopup.do")
    public String userPopup(@RequestParam Map<String, Object> param, Model model) {
        model.addAttribute("result", findService.selectUserList(param));
        return "cocm/find/FindUserPopup";
    }
}
