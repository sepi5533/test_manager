package com.example.gen.base;

import java.util.List;

import org.springframework.web.bind.annotation.RequestMapping;

public class GenericController<T, S extends GenericService<T, ? extends GenericMapper<T>>> {

    protected S service;

    private String filePath;
    private String fileSuffix;

    public GenericController() {
    }

    public GenericController(Class<T> voClass, Class<S> serviceClass, String path, String suffix) {
        this.filePath = "tilessub" + path;
        this.fileSuffix = suffix;
    }

    protected T addReference(T entity) {
        return entity;
    }

    /** View names are built at run time from the class path and the VO name (cpms viewMapper). */
    protected String viewMapper(int action) {
        if (action == GenericCode.LIST) {
            return filePath + "/" + fileSuffix + "List";
        }
        return filePath + "/" + fileSuffix + "View";
    }

    @RequestMapping({"/list.do", "/search.do"})
    public String list(T entity) {
        T vo = addReference(entity);
        List<T> rows = service.list(vo);
        return viewMapper(GenericCode.LIST);
    }

    @RequestMapping("/delete.do")
    public String delete(T entity) {
        service.delete(entity);
        return viewMapper(GenericCode.LIST);
    }

    @RequestMapping("/view.do")
    public String view(T entity) {
        service.view(entity);
        return viewMapper(GenericCode.VIEW);
    }
}
