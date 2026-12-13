package com.testmanager.analyzer.testgen;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.testmanager.analyzer.testgen.fact.GenericTypes;

class GenericTypesTest {

    static final String BASE = """
            package com.tyli.cpms.cosy.generic;
            /** base <X> doc */
            public class GenericController<T, S extends GenericService<T, ? extends GenericMapper<T>>> implements ApplicationContextAware {
                public ModelAndView delete(@ModelAttribute T entity) { return null; }
            }
            """;
    static final String SUB = """
            package com.tyli.cpms.cpcl.sataplcnt;
            import com.tyli.cpms.cosy.generic.GenericController;
            // extends Other<Wrong>
            @RequestMapping("/cpcl/sataplcnt/*")
            public class CpclSatAplcntController extends GenericController<CpclSatAplcntVO, CpclSatAplcntService> {
            }
            """;

    @Test
    void typeVariableFromTheConcreteControllerDeclaration() {
        assertThat(GenericTypes.isTypeVariable("T")).isTrue();
        assertThat(GenericTypes.isTypeVariable("CpclSatAplcntVO")).isFalse();
        assertThat(GenericTypes.resolve(SUB, BASE, "T")).isEqualTo("com.tyli.cpms.cpcl.sataplcnt.CpclSatAplcntVO");
        assertThat(GenericTypes.resolve(SUB, BASE, "S")).isEqualTo("com.tyli.cpms.cpcl.sataplcnt.CpclSatAplcntService");
        assertThat(GenericTypes.resolve(SUB.replace("import com.tyli.cpms.cosy.generic.GenericController;",
                "import com.tyli.cpms.vo.CpclSatAplcntVO;"), BASE, "T")).isEqualTo("com.tyli.cpms.vo.CpclSatAplcntVO");
        assertThat(GenericTypes.resolve(SUB, BASE, "E")).isNull();
        assertThat(GenericTypes.resolve("class A extends B {}", BASE, "T")).isNull();
    }
}
