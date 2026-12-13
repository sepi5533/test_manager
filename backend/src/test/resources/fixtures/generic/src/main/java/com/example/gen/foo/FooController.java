package com.example.gen.foo;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

import com.example.gen.base.GenericController;

@Controller
@RequestMapping("/foo/*")
public class FooController extends GenericController<FooVO, FooService> {

    @Override
    protected FooVO addReference(FooVO entity) {
        return entity;
    }

    @Override
    public String view(FooVO entity) {
        service.view(entity);
        return "fooView";
    }

    @RequestMapping("/target/excel.do")
    public String excel(FooVO entity) {
        return "excel";
    }
}
