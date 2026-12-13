package com.testmanager.analyzer.flow;

import com.testmanager.analyzer.model.CallKind;
import com.testmanager.analyzer.model.MethodFact;

/** STEP_TYPE of a flow step: stereotype first, then the boundary kind, then the class-name suffix. */
public final class StepClassifier {

    private StepClassifier() {
    }

    public static String classify(MethodFact method, CallKind kind) {
        if (kind != null && kind.isBoundary()) {
            return kind.name();
        }
        if (method != null) {
            if (method.getStereotype() != null) {
                return method.getStereotype();
            }
            String cls = method.getClassFqn();
            if (cls.endsWith("Controller")) {
                return "CONTROLLER";
            }
            if (cls.endsWith("Service") || cls.endsWith("ServiceImpl")) {
                return "SERVICE";
            }
            if (cls.endsWith("Dao") || cls.endsWith("DaoImpl") || cls.endsWith("Repository")) {
                return "REPOSITORY";
            }
            if (cls.endsWith("Client")) {
                return "CLIENT";
            }
            if (cls.endsWith("Validator")) {
                return "VALIDATOR";
            }
        }
        return "OTHER";
    }
}
