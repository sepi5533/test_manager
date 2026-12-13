package com.testmanager.analyzer.frontend.link;

import java.util.List;

/**
 * 구분(ROLE_TYPE) of design 2.3 for one controller of a menu:
 * ENTRY — owns the handler of the menu entry URL (React: called on load by the entry page);
 * SCREEN — reached by popup/navigation/redirect and renders a view (JSP only);
 * CALL — reached only by data requests.
 */
public final class RoleClassifier {

    private RoleClassifier() {
    }

    /**
     * @param controllerFqn      controller of the group
     * @param entryControllers   controllers of the entry handler / entry page load calls
     * @param reached            methods of this controller the menu reaches
     * @param react              the menu entry screen is a React route
     */
    public static String classify(String controllerFqn, List<String> entryControllers,
                                  List<ScreenClosureBuilder.ReachedMethod> reached, BackendModel be, boolean react) {
        if (entryControllers.contains(controllerFqn)) {
            return "ENTRY";
        }
        if (!react) {
            for (ScreenClosureBuilder.ReachedMethod r : reached) {
                if ("SCREEN".equals(r.kind()) && be.viewsOf(r.methodId()).stream()
                        .anyMatch(v -> "VIEW".equals(v.getResultType()) || "FORWARD".equals(v.getResultType()))) {
                    return "SCREEN";
                }
            }
        }
        return "CALL";
    }

    /** Display label used by the 표2 report. */
    public static String label(String role) {
        return switch (role) {
            case "ENTRY" -> "진입";
            case "SCREEN" -> "화면";
            case "CALL" -> "호출";
            default -> "-";
        };
    }
}
