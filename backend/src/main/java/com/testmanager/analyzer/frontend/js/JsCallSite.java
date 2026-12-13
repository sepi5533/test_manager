package com.testmanager.analyzer.frontend.js;

import org.mozilla.javascript.ast.AstNode;

/**
 * A place where the browser leaves for the server: $.ajax, fetch, location, form submit,
 * window.open or a configured wrapper (design 5.5 table).
 *
 * @param callType  AJAX / FETCH / LOCATION / FORM / WINDOW_OPEN / WRAPPER
 * @param purpose   DATA / SCREEN / FILE
 * @param relType   POPUP / NAVIGATE / MODAL for SCREEN calls, else null
 * @param method    HTTP method when known
 * @param urlNode   URL expression (null: form action attribute decides)
 * @param dataNode  request data expression or null
 * @param formRef   referenced form ("#frm", "name=frm") for form submission and ajaxSubmit
 */
public record JsCallSite(String callType, String purpose, String relType, String method, AstNode urlNode,
                         AstNode dataNode, String formRef, String wrapperName, JsFunction owner, int line,
                         String literalUrl) {
}
