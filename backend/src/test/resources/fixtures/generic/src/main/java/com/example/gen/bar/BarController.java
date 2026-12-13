package com.example.gen.bar;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

import com.example.gen.base.GenericCode;
import com.example.gen.base.GenericController;
import com.example.gen.foo.FooService;
import com.example.gen.foo.FooVO;

/** Constructor arguments override the class path and the file suffix of viewMapper. */
@Controller
@RequestMapping("/bar/*")
public class BarController extends GenericController<FooVO, FooService> {

    public BarController() {
        super(FooVO.class, FooService.class, "/bar/mng", "BarMng");
    }

    @RequestMapping("/save.do")
    public String save(FooVO entity) {
        return viewMapper(GenericCode.LIST_REDIRECT);
    }
}
