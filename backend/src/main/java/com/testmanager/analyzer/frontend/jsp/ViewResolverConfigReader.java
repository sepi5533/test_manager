package com.testmanager.analyzer.frontend.jsp;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.testmanager.analyzer.config.AnalyzerProperties;
import com.testmanager.analyzer.frontend.adapter.FrontendConfig;
import com.testmanager.analyzer.frontend.adapter.FrontendInventory;
import com.testmanager.analyzer.model.IssueCollector;

/**
 * Reads the JSP view path rule (design 5.1): Spring XML ViewResolver beans, Java config
 * (setPrefix/setSuffix, registry.jsp), Spring Boot spring.mvc.view.*, Tiles definitions, then the
 * analyzer.frontend.jsp defaults.
 */
public final class ViewResolverConfigReader {

    private static final Pattern XML_BEAN = Pattern.compile(
            "<bean\\b[^>]*class\\s*=\\s*\"[^\"]*(?:InternalResourceViewResolver|UrlBasedViewResolver)\"[^>]*?(/>|>(.*?)</bean>)",
            Pattern.DOTALL);
    private static final Pattern XML_PROP = Pattern.compile(
            "<property\\s+name\\s*=\\s*\"(prefix|suffix)\"\\s+value\\s*=\\s*\"([^\"]*)\"");
    private static final Pattern XML_P_NS = Pattern.compile("p:(prefix|suffix)\\s*=\\s*\"([^\"]*)\"");
    private static final Pattern JAVA_SET = Pattern.compile("set(Prefix|Suffix)\\(\\s*\"([^\"]*)\"\\s*\\)");
    private static final Pattern JAVA_REGISTRY = Pattern.compile("\\.jsp\\(\\s*\"([^\"]*)\"\\s*,\\s*\"([^\"]*)\"\\s*\\)");
    private static final Pattern BOOT_PROP = Pattern.compile("spring\\.mvc\\.view\\.(prefix|suffix)\\s*[=:]\\s*(\\S+)");
    private static final Pattern BOOT_YML = Pattern.compile("(?m)^\\s+view:\\s*\\n((?:\\s+(?:prefix|suffix):.*\\n?)+)");
    private static final Pattern CONTEXT_PATH = Pattern.compile("server\\.servlet\\.context-path\\s*[=:]\\s*(\\S+)");

    private ViewResolverConfigReader() {
    }

    public static FrontendConfig read(FrontendInventory inv, AnalyzerProperties.Frontend settings, IssueCollector issues) {
        AnalyzerProperties.Jsp jsp = settings.getJsp();
        FrontendConfig c = new FrontendConfig();
        c.setTechType("JSP");
        c.setWebRoot(webRoot(inv, jsp.getWebappRoot()));
        c.setUrlSuffix(jsp.getUrlSuffix());
        c.getContextPathExprs().addAll(jsp.getContextPathExprs());
        c.getContextPaths().addAll(settings.getContextPaths());

        String prefix = null;
        String suffix = null;
        String source = "DEFAULT";
        List<String> tilesXml = new ArrayList<>();
        for (Path x : inv.xmlFiles()) {
            String xml = inv.read(x, null);
            if (TilesReader.isTiles(xml)) {
                tilesXml.add(xml);
                continue;
            }
            if (prefix == null && xml.contains("ViewResolver")) {
                Matcher b = XML_BEAN.matcher(xml);
                while (b.find() && prefix == null) {
                    String bean = b.group(0);
                    for (Pattern p : List.of(XML_PROP, XML_P_NS)) {
                        Matcher m = p.matcher(bean);
                        while (m.find()) {
                            if ("prefix".equals(m.group(1))) {
                                prefix = m.group(2);
                            } else {
                                suffix = m.group(2);
                            }
                        }
                    }
                    source = prefix != null ? "XML" : source;
                }
            }
        }
        if (prefix == null) {
            for (Path j : inv.javaFiles()) {
                String code = inv.read(j, null);
                if (!code.contains("ViewResolver")) {
                    continue;
                }
                Matcher r = JAVA_REGISTRY.matcher(code);
                if (r.find()) {
                    prefix = r.group(1);
                    suffix = r.group(2);
                } else {
                    Matcher m = JAVA_SET.matcher(code);
                    while (m.find()) {
                        if ("Prefix".equals(m.group(1))) {
                            prefix = m.group(2);
                        } else {
                            suffix = m.group(2);
                        }
                    }
                }
                if (prefix != null) {
                    source = "JAVA";
                    break;
                }
            }
        }
        for (Path p : inv.propertyFiles()) {
            String text = inv.read(p, null);
            Matcher cp = CONTEXT_PATH.matcher(text);
            if (cp.find() && !cp.group(1).equals("/")) {
                c.getContextPaths().add(cp.group(1));
            }
            if (prefix != null) {
                continue;
            }
            Matcher m = BOOT_PROP.matcher(text);
            while (m.find()) {
                if ("prefix".equals(m.group(1))) {
                    prefix = m.group(2);
                } else {
                    suffix = m.group(2);
                }
            }
            Matcher y = BOOT_YML.matcher(text);
            if (prefix == null && text.contains("mvc:") && y.find()) {
                for (String line : y.group(1).split("\\n")) {
                    String[] kv = line.trim().split(":\\s*", 2);
                    if (kv.length == 2 && kv[0].equals("prefix")) {
                        prefix = kv[1].trim();
                    } else if (kv.length == 2 && kv[0].equals("suffix")) {
                        suffix = kv[1].trim();
                    }
                }
            }
            if (prefix != null) {
                source = "BOOT";
            }
        }
        if (!tilesXml.isEmpty()) {
            TilesReader.Tiles t = TilesReader.read(tilesXml);
            c.getTilesDefinitions().putAll(t.bodies());
            c.getLayoutWebPaths().addAll(t.layouts());
            if (!t.bodies().isEmpty()) {
                source = source.equals("DEFAULT") ? "TILES" : source + "+TILES";
            }
        }
        c.setViewPrefix(prefix != null ? strip(prefix) : jsp.getViewPrefix());
        c.setViewSuffix(suffix != null ? strip(suffix) : jsp.getViewSuffix());
        c.setViewConfigSource(source);
        return c;
    }

    private static String strip(String v) {
        return v.replace("\"", "").replace("'", "").trim();
    }

    private static Path webRoot(FrontendInventory inv, String configured) {
        Path conf = inv.root().resolve(configured).normalize();
        for (Path w : inv.webRoots()) {
            if (w.normalize().equals(conf)) {
                return w;
            }
        }
        if (java.nio.file.Files.isDirectory(conf)) {
            return conf;
        }
        return inv.webRoots().isEmpty() ? inv.root() : inv.webRoots().get(0);
    }
}
