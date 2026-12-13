package com.testmanager.analyzer.frontend.js;

/**
 * An event binding: element reference ("#btnSave", "name=frm", null for LOAD) → handler.
 *
 * @param eventType   CLICK / SUBMIT / CHANGE / ENTER / LOAD / CUSTOM
 * @param bindType    ATTRIBUTE / JQUERY / LISTENER
 * @param handlerName named handler function, or null when {@code handler} is an inline function
 */
public record JsBinding(String elementRef, String eventType, String bindType, String handlerName,
                        JsFunction handler, int line, String file) {
}
