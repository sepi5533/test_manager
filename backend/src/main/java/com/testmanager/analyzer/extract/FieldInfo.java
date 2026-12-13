package com.testmanager.analyzer.extract;

/**
 * A declared field: used to find the type behind "fieldName.call()" and its @Qualifier.
 * qualifiedType is computed in the declaring file's import context.
 */
public record FieldInfo(String name, String typeText, String qualifiedType, String qualifier) {
}
