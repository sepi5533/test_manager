package com.testmanager.analyzer.model;

import java.util.List;

/** Inheritance of the project: TB_TYPE_REL and TB_METHOD_OVERRIDE rows. */
public record InheritanceFacts(List<TypeRel> types, List<Override> overrides) {

    /** kind EXTENDS / IMPLEMENTS; project: the supertype is in the analyzed source. */
    public record TypeRel(String type, String superType, String kind, boolean project) {
    }

    /** rule SIGNATURE, or ARITY for a generic supertype (name and number of arguments). */
    public record Override(long methodId, long superMethodId, String rule) {
    }
}
