package tmunit;

import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.GenericArrayType;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.lang.reflect.WildcardType;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Assertions;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.engine.discovery.DiscoverySelectors;
import org.junit.platform.launcher.TestExecutionListener;
import org.junit.platform.launcher.TestIdentifier;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;
import org.mockito.Mockito;
import org.mockito.invocation.InvocationOnMock;
import org.mockito.stubbing.Answer;

/**
 * Runs one method of the target system inside a JUnit test and records what went in and came out. TestManager copies this file
 * into its work folder and compiles it against the target's classes; the target's sources are not touched.
 *
 * <p>Services the object needs are replaced by mock objects; their calls are part of the result. Values are written as plain
 * Map / List / text / number and turned into the types the method declares. Markers: {"$sample": true} any valid value,
 * {"$exception": "message", "type": "class"} an exception (a stub throws it, a Supplier returns it).
 */
public final class Unit {

    /** test method → record of its run, read by {@link #main} */
    static final Map<String, Map<String, Object>> DONE = new LinkedHashMap<>();
    private static final int DEPTH = 6;
    private static final int MAX_ITEMS = 200;

    private final String id;
    private final String className;
    private final String methodName;
    private final List<String> types = new ArrayList<>();
    private final List<String> names = new ArrayList<>();
    private final List<Object> values = new ArrayList<>();
    private boolean emptyMocks;
    private Map<String, Object> stubs = Map.of();
    private Map<String, Object> self = Map.of();
    private Map<String, Object> expected;
    private List<String> ignore = List.of();
    private List<String> keys = List.of();
    private final List<Object> calls = new ArrayList<>();
    private Map<String, Object> how;
    private Outside outside;
    private boolean recording;

    private Unit(String id, String className, String methodName) {
        this.id = id;
        this.className = className;
        this.methodName = methodName;
    }

    // ------------------------------------------------------------ what the generated test says

    public static Unit of(String id, String className, String methodName) {
        return new Unit(id, className, methodName);
    }

    public Unit arg(String type, String name, Object value) {
        types.add(type);
        names.add(name);
        values.add(value);
        return this;
    }

    /** Mock objects answer with empty values instead of samples. */
    public Unit emptyMocks() {
        this.emptyMocks = true;
        return this;
    }

    /** "Type.method" or "method" → value the mock object returns. */
    public Unit stubs(Map<String, Object> m) {
        this.stubs = m;
        return this;
    }

    /** Field name → value of the object the method belongs to. */
    public Unit self(Map<String, Object> m) {
        this.self = m;
        return this;
    }

    /** Keys a sample row (Map) has: the ones the source reads. */
    public Unit keys(String... k) {
        this.keys = List.of(k);
        return this;
    }

    /** The object talks to a mail or HTTP server that stands in for the real one; what arrives there is part of the result. */
    public Unit outside(Map<String, Object> m) {
        this.how = m;
        return this;
    }

    /** Paths left out of the comparison; [*] is any position. */
    public Unit ignore(String... paths) {
        this.ignore = List.of(paths);
        return this;
    }

    /** {"return": ..} or {"throws": {..}}, and "calls": [..]; without it the run only records. */
    public Unit expect(Map<String, Object> m) {
        this.expected = m;
        return this;
    }

    public static Map<String, Object> map(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }

    public static List<Object> list(Object... v) {
        return new ArrayList<>(Arrays.asList(v));
    }

    public static BigDecimal num(String v) {
        return new BigDecimal(v);
    }

    // ------------------------------------------------------------ running

    public void run() throws Throwable {
        try {
            call();
        } finally {
            if (outside != null) {
                outside.close();
            }
        }
    }

    private void call() throws Throwable {
        Map<String, Object> rec = new LinkedHashMap<>();
        DONE.put(id, rec);
        Method method;
        Object[] args;
        Object target = null;
        try {
            if (how != null) {
                outside = new Outside(how);
            }
            Class<?> type = load(className);
            method = method(type);
            method.setAccessible(true);
            rec.put("returnType", method.getGenericReturnType().getTypeName().replaceAll("[\\w.]+[.$](\\w+)", "$1"));
            Type[] ts = method.getGenericParameterTypes();
            args = new Object[ts.length];
            for (int i = 0; i < ts.length; i++) {
                try {
                    args[i] = to(ts[i], values.get(i));
                } catch (RuntimeException e) {
                    throw new IllegalArgumentException("입력값 " + names.get(i) + "을(를) " + types.get(i) + "(으)로 만들 수 없음: " + e.getMessage(), e);
                }
            }
            if (!Modifier.isStatic(method.getModifiers())) {
                target = instance(type);
            }
        } catch (Throwable e) {
            rec.put("setupError", e instanceof IllegalArgumentException ? e.getMessage() : String.valueOf(e));
            throw e;
        }
        Map<String, Object> in = new LinkedHashMap<>();
        for (int i = 0; i < args.length; i++) {
            in.put(names.get(i), plain(args[i], 0, new IdentityHashMap<>()));
        }
        Map<String, Node> fi = new LinkedHashMap<>();
        in.forEach((k, v) -> flat(k, v, fi));
        List<Object> inputs = new ArrayList<>();
        fi.forEach((k, v) -> inputs.add(map("path", k, "type", v.type, "value", v.text)));
        rec.put("inputs", inputs);

        if (expected == null) { // for the one who writes the test: the values in full, and the switches of the object
            rec.put("args", in);
            rec.put("flags", target == null ? List.of() : Arrays.stream(target.getClass().getDeclaredFields())
                    .filter(f -> f.getType() == boolean.class && !Modifier.isStatic(f.getModifiers())).map(Field::getName).toList());
        }
        Map<String, Object> got = new LinkedHashMap<>();
        recording = true;
        try {
            Object r = method.invoke(target, args);
            got.put("return", method.getReturnType() == void.class ? "(반환값 없음)" : plain(r, 0, new IdentityHashMap<>()));
        } catch (InvocationTargetException e) {
            Throwable t = e.getCause();
            if (t instanceof VirtualMachineError) {
                throw t;
            }
            got.put("throws", thrown(t, 0, new IdentityHashMap<>()));
            StackTraceElement[] st = t.getStackTrace();
            rec.put("thrownAt", Arrays.stream(st).filter(s -> !s.getClassName().startsWith("java.") && !s.getClassName().startsWith("jdk."))
                    .limit(3).map(StackTraceElement::toString).toList());
        } finally {
            recording = false;
        }
        got.put("calls", new ArrayList<>(calls));
        if (outside != null) {
            got.put("sent", outside.arrived());
            got.replaceAll((k, v) -> outside.steady(v));
        }
        rec.put("actual", got);
        if (expected == null) {
            return;
        }
        Map<String, Node> fw = new LinkedHashMap<>();
        Map<String, Node> fg = new LinkedHashMap<>();
        flat("", expected, fw);
        flat("", got, fg);
        for (String part : List.of("calls", "sent")) {
            if (!expected.containsKey(part)) {
                fg.keySet().removeIf(k -> k.startsWith(part));
            }
        }
        Set<String> keys = new LinkedHashSet<>(fw.keySet());
        keys.addAll(fg.keySet());
        List<Object> diff = new ArrayList<>();
        List<String> bad = new ArrayList<>();
        List<String> skip = ignore.stream().map(p -> "\\Q" + p.replace("[*]", "\\E\\[\\d+]\\Q") + "\\E(?:[.\\[ ].*)?").toList();
        for (String k : keys) {
            Node w = fw.get(k);
            Node g = fg.get(k);
            String r = skip.stream().anyMatch(k::matches) ? "SKIP" : w != null && w.same(g) ? "SAME" : "DIFF";
            if ("DIFF".equals(r)) {
                bad.add(k);
            }
            diff.add(map("path", k, "wantType", w == null ? null : w.type, "want", w == null ? "(없음)" : w.text,
                    "gotType", g == null ? null : g.type, "got", g == null ? "(없음)" : g.text, "result", r));
        }
        rec.put("diff", diff);
        rec.put("mismatch", bad);
        Assertions.assertTrue(bad.isEmpty(), () -> "불일치 항목: " + bad);
    }

    private static Class<?> load(String fqn) throws ClassNotFoundException {
        String n = fqn;
        while (true) {
            try {
                return Class.forName(n);
            } catch (ClassNotFoundException e) {
                int dot = n.lastIndexOf('.');
                if (dot < 0) {
                    throw new ClassNotFoundException("컴파일된 클래스가 없음: " + fqn);
                }
                n = n.substring(0, dot) + "$" + n.substring(dot + 1); // nested class
            }
        }
    }

    private Method method(Class<?> type) {
        List<Method> named = Arrays.stream(type.getDeclaredMethods()).filter(m -> m.getName().equals(methodName) && !m.isBridge() && !m.isSynthetic()).toList();
        List<String> want = types.stream().map(Unit::raw).toList();
        List<Method> hit = named.stream().filter(m -> m.getParameterCount() == want.size()).toList();
        if (hit.size() > 1) {
            hit = hit.stream().filter(m -> {
                List<String> have = Arrays.stream(m.getParameterTypes()).map(c -> raw(c.getSimpleName())).toList();
                return have.equals(want);
            }).toList();
        }
        if (hit.size() != 1) {
            throw new IllegalArgumentException(type.getSimpleName() + "." + methodName + "(" + String.join(", ", types) + ")을(를) 컴파일된 클래스에서 찾지 못함. 분석한 소스와 컴파일된 클래스가 다를 수 있음");
        }
        return hit.get(0);
    }

    /** java.util.Map<String, Object> → Map, String... → String[] */
    private static String raw(String type) {
        String t = type.replaceAll("<.*>", "").replaceAll("@\\w+\\s+|\\bfinal\\s+", "").replace("...", "[]").replaceAll("\\s+", "");
        return t.substring(t.lastIndexOf('.') + 1);
    }

    // ------------------------------------------------------------ making values

    private Object instance(Class<?> type) throws Exception {
        if (type.isInterface() || Modifier.isAbstract(type.getModifiers())) {
            throw new IllegalArgumentException("구현이 없는 타입(인터페이스, 추상 클래스)이라 만들 수 없음: " + type.getSimpleName());
        }
        Object o;
        if (type.isRecord()) {
            o = record(type, self, 0);
        } else if (type.isEnum()) {
            return type.getEnumConstants()[0];
        } else {
            Constructor<?>[] cs = type.getDeclaredConstructors();
            Constructor<?> c = Arrays.stream(cs).filter(x -> Arrays.stream(x.getAnnotations()).anyMatch(a -> a.annotationType().getSimpleName().equals("Autowired")))
                    .findFirst().orElseGet(() -> Arrays.stream(cs).filter(x -> !x.isSynthetic())
                            .max(java.util.Comparator.comparingInt(Constructor::getParameterCount)).orElseThrow());
            c.setAccessible(true);
            Type[] ts = c.getGenericParameterTypes();
            Object[] a = new Object[ts.length];
            for (int i = 0; i < ts.length; i++) {
                String at = outside == null || cls(ts[i]) != String.class ? null : outside.address(setting(c.getParameters()[i]) + " " + c.getParameters()[i].getName());
                a[i] = at != null ? at : sample(ts[i], 1);
            }
            try {
                o = c.newInstance(a);
            } catch (InvocationTargetException e) {
                throw new IllegalArgumentException(type.getSimpleName() + " 객체를 만들지 못함: " + e.getCause());
            }
        }
        for (Class<?> k = type; k != null && k != Object.class; k = k.getSuperclass()) {
            for (Field f : k.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers()) || type.isRecord()) {
                    continue;
                }
                boolean injected = Arrays.stream(f.getAnnotations()).anyMatch(x -> Set.of("Autowired", "Resource", "Inject", "Value").contains(x.annotationType().getSimpleName()));
                if (self.containsKey(f.getName()) || injected) {
                    f.setAccessible(true);
                    if (self.containsKey(f.getName())) {
                        f.set(o, to(f.getGenericType(), self.get(f.getName())));
                    } else if (f.get(o) == null) {
                        String at = outside == null || f.getType() != String.class ? null : outside.address(setting(f) + " " + f.getName());
                        f.set(o, at != null ? at : sample(f.getGenericType(), 1));
                    }
                }
            }
        }
        return o;
    }

    /** Text of @Value on a parameter or field. */
    private static String setting(java.lang.reflect.AnnotatedElement e) {
        for (java.lang.annotation.Annotation a : e.getAnnotations()) {
            if (a.annotationType().getSimpleName().equals("Value")) {
                try {
                    return String.valueOf(a.annotationType().getMethod("value").invoke(a));
                } catch (ReflectiveOperationException x) {
                    return "";
                }
            }
        }
        return "";
    }

    /** {"$exception": message, "type": class name} */
    private static Exception exception(Map<?, ?> m) {
        String text = String.valueOf(m.get("$exception"));
        if (m.get("type") == null) {
            return new IllegalStateException(text);
        }
        try {
            return (Exception) load(String.valueOf(m.get("type"))).getConstructor(String.class).newInstance(text);
        } catch (ReflectiveOperationException | ClassCastException e) {
            throw new IllegalArgumentException("예외를 만들 수 없음: " + m.get("type"));
        }
    }

    /** ObjectProvider and the like hand out one object of their type. */
    private Object provider(Type type) {
        Object[] one = new Object[1];
        return Mockito.mock(cls(type), (Answer<Object>) inv -> {
            if (!(inv.getMethod().getGenericReturnType() instanceof java.lang.reflect.TypeVariable<?>)) {
                return Mockito.RETURNS_DEFAULTS.answer(inv);
            }
            return one[0] != null ? one[0] : (one[0] = sample(arg(type, 0), 1));
        });
    }

    private Object mock(Class<?> c) {
        if (outside != null) {
            try {
                Object real = outside.client(c);
                if (real != null) {
                    return real;
                }
            } catch (ReflectiveOperationException e) {
                throw new IllegalArgumentException("외부 연계 클라이언트를 만들지 못함: " + c.getSimpleName() + " " + e);
            }
        }
        Answer<Object> answer = this::answer;
        try {
            return Mockito.mock(c, answer);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("모의 객체로 바꿀 수 없는 타입: " + c.getSimpleName());
        }
    }

    private Object answer(InvocationOnMock inv) throws Throwable {
        Method m = inv.getMethod();
        String owner = Mockito.mockingDetails(inv.getMock()).getMockCreationSettings().getTypeToMock().getSimpleName();
        if (m.getName().equals("toString") && m.getParameterCount() == 0) {
            return "모의 " + owner;
        }
        if (recording) {
            recording = false; // rendering the arguments must not record
            List<Object> a = new ArrayList<>();
            Arrays.stream(inv.getRawArguments()).forEach(x -> a.add(plain(x, 0, new IdentityHashMap<>())));
            calls.add(outside != null ? map("method", owner + "." + m.getName(), "args", a) // item by item: a delivery record has many
                    : cut(owner + "." + m.getName() + "(" + a.stream().map(Unit::text).collect(Collectors.joining(", ")) + ")", 1000));
            recording = true;
        }
        for (String k : List.of(owner + "." + m.getName(), m.getName())) {
            if (stubs.containsKey(k)) {
                Object v = stubs.get(k);
                if (v instanceof Map<?, ?> x && x.containsKey("$exception")) {
                    throw exception(x);
                }
                return m.getReturnType() == void.class ? null : to(m.getGenericReturnType(), v);
            }
        }
        if (m.getReturnType() == void.class) {
            return null;
        }
        return emptyMocks ? empty(m.getReturnType()) : sample(m.getGenericReturnType(), 1);
    }

    private static Object empty(Class<?> c) {
        if (c == boolean.class || c == Boolean.class) {
            return false;
        }
        if (c.isPrimitive()) {
            return number(c, BigDecimal.ZERO);
        }
        if (c == String.class) {
            return "";
        }
        if (Map.class == c) {
            return new LinkedHashMap<>();
        }
        if (c == Optional.class) {
            return Optional.empty();
        }
        if (c == Set.class) {
            return new LinkedHashSet<>();
        }
        return c.isAssignableFrom(ArrayList.class) && c != Object.class ? new ArrayList<>() : c.isArray() ? Array.newInstance(c.getComponentType(), 0) : null;
    }

    /** Any valid value of a type; services become mock objects. */
    private Object sample(Type type, int depth) {
        Class<?> c = cls(type);
        if (depth > DEPTH) {
            return empty(c);
        }
        if (c == String.class || c == CharSequence.class || c == Object.class) {
            return "TM";
        }
        if (c == boolean.class || c == Boolean.class) {
            return true;
        }
        if (c == char.class || c == Character.class) {
            return 'T';
        }
        if (c == LocalDate.class) {
            return LocalDate.of(2026, 12, 31);
        }
        if (c == LocalDateTime.class) {
            return LocalDateTime.of(2026, 12, 31, 9, 0);
        }
        if (c == LocalTime.class) {
            return LocalTime.of(9, 0);
        }
        if (c == java.time.Clock.class) {
            return java.time.Clock.fixed(java.time.Instant.parse("2026-12-31T00:00:00Z"), java.time.ZoneId.of("Asia/Seoul"));
        }
        if (c == Path.class) {
            return Path.of("tm-unit-sample.txt");
        }
        Object n = number(c, BigDecimal.ONE);
        if (n != null) {
            return n;
        }
        if (c.isEnum()) {
            return c.getEnumConstants()[0];
        }
        if (c == Optional.class) {
            return Optional.of(sample(arg(type, 0), depth + 1));
        }
        if (Map.class == c) {
            Map<Object, Object> m = new LinkedHashMap<>();
            if (!keys.isEmpty() && cls(arg(type, 0)) == String.class && cls(arg(type, 1)).isAssignableFrom(String.class)) {
                keys.forEach(k -> m.put(k, "TM_" + k)); // each value tells its key: swapped columns show
                return m;
            }
            m.put(sample(arg(type, 0), depth + 1), sample(arg(type, 1), depth + 1));
            return m;
        }
        if (c.isArray()) {
            Object a = Array.newInstance(c.getComponentType(), 1);
            Array.set(a, 0, sample(type instanceof GenericArrayType g ? g.getGenericComponentType() : c.getComponentType(), depth + 1));
            return a;
        }
        if (Set.class == c) {
            return new LinkedHashSet<>(List.of(sample(arg(type, 0), depth + 1)));
        }
        if (Iterable.class.isAssignableFrom(c) && c.isAssignableFrom(ArrayList.class)) {
            return new ArrayList<>(List.of(sample(arg(type, 0), depth + 1)));
        }
        if (c.isRecord()) {
            return record(c, Map.of(), depth);
        }
        return Set.of("ObjectProvider", "ObjectFactory", "Provider").contains(c.getSimpleName()) ? provider(type) : mock(c);
    }

    private Object record(Class<?> c, Map<?, ?> v, int depth) {
        RecordComponent[] rc = c.getRecordComponents();
        Object[] a = new Object[rc.length];
        Class<?>[] ts = new Class<?>[rc.length];
        for (int i = 0; i < rc.length; i++) {
            ts[i] = rc[i].getType();
            a[i] = v.containsKey(rc[i].getName()) ? to(rc[i].getGenericType(), v.get(rc[i].getName())) : sample(rc[i].getGenericType(), depth + 1);
        }
        return create(c, ts, a);
    }

    private static Object create(Class<?> c, Class<?>[] ts, Object[] a) {
        try {
            Constructor<?> k = c.getDeclaredConstructor(ts);
            k.setAccessible(true);
            return k.newInstance(a);
        } catch (InvocationTargetException e) {
            throw new IllegalArgumentException(c.getSimpleName() + " 생성 거부: " + e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException(c.getSimpleName() + " 생성 실패: " + e);
        }
    }

    /** A plain value as the declared type. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private Object to(Type type, Object v) {
        Class<?> c = cls(type);
        if (v == null) {
            if (c.isPrimitive()) {
                throw new IllegalArgumentException("null을 넣을 수 없는 타입 " + c.getSimpleName());
            }
            return null;
        }
        if (v instanceof Map<?, ?> m && m.containsKey("$sample")) {
            return sample(type, 0);
        }
        if (c == Supplier.class) {
            return (Supplier<Object>) () -> v instanceof Map<?, ?> m && m.containsKey("$exception")
                    ? exception(m) : to(arg(type, 0), v);
        }
        if (c == Object.class) {
            return v instanceof BigDecimal d && d.scale() <= 0 && d.precision() < 10 ? (Object) d.intValue() : v;
        }
        if (c == String.class || c == CharSequence.class) {
            if (v instanceof Map || v instanceof List) {
                throw new IllegalArgumentException("문자가 필요함");
            }
            return v.toString();
        }
        if (c == boolean.class || c == Boolean.class) {
            return Boolean.valueOf(v.toString());
        }
        if (c == char.class || c == Character.class) {
            return v.toString().charAt(0);
        }
        try {
            Object n = number(c, v instanceof BigDecimal d ? d : v instanceof String s && c != byte[].class && numeric(c) ? new BigDecimal(s) : BigDecimal.ZERO);
            if (n != null) {
                return n;
            }
            if (c == LocalDate.class) {
                return LocalDate.parse(v.toString());
            }
            if (c == LocalDateTime.class) {
                return LocalDateTime.parse(v.toString());
            }
            if (c == LocalTime.class) {
                return LocalTime.parse(v.toString());
            }
        } catch (NumberFormatException | java.time.DateTimeException e) {
            throw new IllegalArgumentException("형식이 맞지 않는 값 " + v);
        }
        if (c == Path.class) {
            return Path.of(v.toString());
        }
        if (c.isEnum()) {
            return Enum.valueOf((Class<Enum>) c, v.toString());
        }
        if (c == Optional.class) {
            return Optional.of(to(arg(type, 0), v));
        }
        if (c == byte[].class && v instanceof String s) {
            return s.getBytes(StandardCharsets.UTF_8);
        }
        if (v instanceof List<?> l) {
            if (c.isArray()) {
                Object a = Array.newInstance(c.getComponentType(), l.size());
                for (int i = 0; i < l.size(); i++) {
                    Array.set(a, i, to(type instanceof GenericArrayType g ? g.getGenericComponentType() : c.getComponentType(), l.get(i)));
                }
                return a;
            }
            Collection<Object> out = c == Set.class ? new LinkedHashSet<>() : new ArrayList<>();
            if (!c.isInstance(out)) {
                throw new IllegalArgumentException("목록을 넣을 수 없는 타입 " + c.getSimpleName());
            }
            l.forEach(x -> out.add(to(arg(type, 0), x)));
            return out;
        }
        if (v instanceof Map<?, ?> m) {
            if (Map.class.isAssignableFrom(c)) {
                if (!c.isAssignableFrom(LinkedHashMap.class)) {
                    throw new IllegalArgumentException("Map을 넣을 수 없는 타입 " + c.getSimpleName());
                }
                Map<Object, Object> out = new LinkedHashMap<>();
                m.forEach((k, x) -> out.put(to(arg(type, 0), k), to(arg(type, 1), x)));
                return out;
            }
            if (c.isRecord()) {
                return record(c, m, 0);
            }
            return bean(c, m);
        }
        throw new IllegalArgumentException("값을 넣을 수 없는 타입 " + c.getSimpleName());
    }

    /** An object with an empty constructor gets its fields; anything else becomes a mock object whose methods return the values. */
    private Object bean(Class<?> c, Map<?, ?> m) {
        try {
            Constructor<?> k = c.getDeclaredConstructor();
            k.setAccessible(true);
            Object o = k.newInstance();
            for (Map.Entry<?, ?> e : m.entrySet()) {
                Field f = null;
                for (Class<?> x = c; x != null && f == null; x = x.getSuperclass()) {
                    f = Arrays.stream(x.getDeclaredFields()).filter(y -> y.getName().equals(e.getKey())).findFirst().orElse(null);
                }
                if (f == null) {
                    throw new IllegalArgumentException(c.getSimpleName() + "에 항목이 없음: " + e.getKey());
                }
                f.setAccessible(true);
                f.set(o, to(f.getGenericType(), e.getValue()));
            }
            return o;
        } catch (NoSuchMethodException | InstantiationException e) {
            return Mockito.mock(c, (Answer<Object>) inv -> m.containsKey(inv.getMethod().getName())
                    ? to(inv.getMethod().getGenericReturnType(), m.get(inv.getMethod().getName())) : answer(inv));
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException(c.getSimpleName() + " 생성 실패: " + e);
        }
    }

    private static boolean numeric(Class<?> c) {
        return c == int.class || c == Integer.class || c == long.class || c == Long.class || c == short.class || c == Short.class || c == byte.class
                || c == Byte.class || c == double.class || c == Double.class || c == float.class || c == Float.class || c == BigDecimal.class
                || c == BigInteger.class || c == Number.class;
    }

    /** null: not a number type */
    private static Object number(Class<?> c, BigDecimal v) {
        return c == int.class || c == Integer.class ? (Object) v.intValue() : c == long.class || c == Long.class ? (Object) v.longValue()
                : c == short.class || c == Short.class ? (Object) v.shortValue() : c == byte.class || c == Byte.class ? (Object) v.byteValue()
                : c == double.class || c == Double.class ? (Object) v.doubleValue() : c == float.class || c == Float.class ? (Object) v.floatValue()
                : c == BigInteger.class ? v.toBigInteger() : c == BigDecimal.class || c == Number.class ? v : null;
    }

    private static Class<?> cls(Type t) {
        return t instanceof Class<?> c ? c : t instanceof ParameterizedType p ? (Class<?>) p.getRawType()
                : t instanceof WildcardType w ? cls(w.getUpperBounds()[0]) : t instanceof java.lang.reflect.TypeVariable<?> v ? cls(v.getBounds()[0])
                : t instanceof GenericArrayType g ? Array.newInstance(cls(g.getGenericComponentType()), 0).getClass() : Object.class;
    }

    private static Type arg(Type t, int i) {
        return t instanceof ParameterizedType p && p.getActualTypeArguments().length > i ? p.getActualTypeArguments()[i] : Object.class;
    }

    // ------------------------------------------------------------ reading values

    /** A value that keeps its type name: dates, enums, files, objects without readable content. */
    private record Typed(String type, String text) {
    }

    private static Object plain(Object o, int depth, IdentityHashMap<Object, Object> seen) {
        if (o == null || o instanceof String || o instanceof Number || o instanceof Boolean) {
            return o;
        }
        Class<?> c = o.getClass();
        if (o instanceof Character || o instanceof Enum<?> || c.getName().startsWith("java.time.") || o instanceof java.util.UUID || o instanceof Path) {
            return new Typed(o instanceof Path ? "Path" : c.getSimpleName(), o instanceof Enum<?> e ? e.name() : o.toString());
        }
        if (o instanceof byte[] b) {
            return new Typed("byte[]", b.length + "바이트");
        }
        if (Mockito.mockingDetails(o).isMock()) {
            return new Typed("모의 객체", Mockito.mockingDetails(o).getMockCreationSettings().getTypeToMock().getSimpleName());
        }
        if (depth > DEPTH || seen.put(o, o) != null) {
            return new Typed(c.getSimpleName(), "(생략)");
        }
        try {
            if (o instanceof Map<?, ?> m) {
                Map<String, Object> out = new LinkedHashMap<>();
                m.entrySet().stream().limit(MAX_ITEMS).forEach(e -> out.put(String.valueOf(e.getKey()), plain(e.getValue(), depth + 1, seen)));
                return out;
            }
            if (o instanceof Set<?> l && !(o instanceof LinkedHashSet) && !(o instanceof java.util.SortedSet)) { // its order changes with every process
                return l.stream().limit(MAX_ITEMS).map(x -> plain(x, depth + 1, seen)).sorted(java.util.Comparator.comparing(Unit::text))
                        .collect(Collectors.toCollection(ArrayList::new));
            }
            if (o instanceof Collection<?> l) {
                return l.stream().limit(MAX_ITEMS).map(x -> plain(x, depth + 1, seen)).collect(Collectors.toCollection(ArrayList::new));
            }
            if (c.isArray()) {
                List<Object> out = new ArrayList<>();
                for (int i = 0; i < Math.min(MAX_ITEMS, Array.getLength(o)); i++) {
                    out.add(plain(Array.get(o, i), depth + 1, seen));
                }
                return out;
            }
            if (o instanceof Optional<?> p) {
                return p.map(x -> plain(x, depth + 1, seen)).orElse(null);
            }
            if (o instanceof Throwable t) {
                return thrown(t, depth, seen);
            }
            if (c.isSynthetic() || c.isHidden() || c.getName().contains("$$Lambda")) {
                return new Typed("함수", "(생략)");
            }
            if (c.getName().startsWith("java.") || c.getName().startsWith("jdk.") || c.getName().startsWith("org.springframework.")) {
                String s = String.valueOf(o);
                return new Typed(c.getSimpleName(), s.matches("(?s).*@[0-9a-f]{4,}.*") ? "(내용 표시 불가)" : s);
            }
            return fields(o, c, Object.class, depth, seen);
        } finally {
            seen.remove(o);
        }
    }

    private static Map<String, Object> fields(Object o, Class<?> from, Class<?> stop, int depth, IdentityHashMap<Object, Object> seen) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (Class<?> k = from; k != null && k != stop && !k.getName().startsWith("java."); k = k.getSuperclass()) {
            for (Field f : k.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers()) || f.isSynthetic()) {
                    continue;
                }
                try {
                    f.setAccessible(true);
                    out.putIfAbsent(f.getName(), plain(f.get(o), depth + 1, seen));
                } catch (ReflectiveOperationException | RuntimeException e) {
                    out.putIfAbsent(f.getName(), new Typed("", "(읽을 수 없음)"));
                }
            }
        }
        return out;
    }

    private static Map<String, Object> thrown(Throwable t, int depth, IdentityHashMap<Object, Object> seen) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("type", t.getClass().getSimpleName());
        out.put("message", t.getMessage());
        if (!t.getClass().getName().startsWith("java.") && !t.getClass().getName().startsWith("org.")) {
            fields(t, t.getClass(), RuntimeException.class, depth, seen).forEach(out::putIfAbsent);
        }
        return out;
    }

    private record Node(String type, String text, Object value) {

        /** Same kind and value; 1 and 1.0 are the same number, "90" and 90 are not the same. */
        boolean same(Node o) {
            if (o == null) {
                return false;
            }
            if (value instanceof Number && o.value instanceof Number) {
                return new BigDecimal(value.toString()).compareTo(new BigDecimal(o.value.toString())) == 0;
            }
            Object a = value instanceof Typed t ? t.text : value;
            Object b = o.value instanceof Typed t ? t.text : o.value;
            return Objects.equals(a, b);
        }
    }

    private static void flat(String path, Object o, Map<String, Node> out) {
        if (o instanceof Map<?, ?> m) {
            if (m.isEmpty()) {
                out.put(path, new Node("항목 묶음", "(항목 없음)", "{}"));
            }
            m.forEach((k, v) -> flat(path.isEmpty() ? String.valueOf(k) : path + "." + k, v, out));
        } else if (o instanceof List<?> l) {
            out.put(path + " 건수", new Node("목록", String.valueOf(l.size()), l.size()));
            for (int i = 0; i < l.size(); i++) {
                flat(path + "[" + i + "]", l.get(i), out);
            }
        } else {
            out.put(path, new Node(o == null ? "" : o instanceof Typed t ? t.type : o.getClass().getSimpleName(), text(o), o));
        }
    }

    private static String text(Object o) {
        return o == null ? "null" : o instanceof Typed t ? t.text : o instanceof String s ? "\"" + s + "\""
                : o instanceof Map<?, ?> m ? m.entrySet().stream().map(e -> e.getKey() + "=" + text(e.getValue())).sorted().collect(Collectors.joining(", ", "{", "}"))
                : o instanceof List<?> l ? l.stream().map(Unit::text).collect(Collectors.joining(", ", "[", "]")) : o.toString();
    }

    private static String cut(String s, int max) {
        return s.length() > max ? s.substring(0, max) + "…" : s;
    }

    // ------------------------------------------------------------ JSON and start

    static String json(Object o) {
        if (o == null || o instanceof Boolean) {
            return String.valueOf(o);
        }
        if (o instanceof Double || o instanceof Float) {
            return Double.isFinite(((Number) o).doubleValue()) ? o.toString() : "\"" + o + "\"";
        }
        if (o instanceof Number) {
            return o.toString();
        }
        if (o instanceof Map<?, ?> m) {
            return m.entrySet().stream().map(e -> json(String.valueOf(e.getKey())) + ":" + json(e.getValue())).collect(Collectors.joining(",", "{", "}"));
        }
        if (o instanceof Collection<?> l) {
            return l.stream().map(Unit::json).collect(Collectors.joining(",", "[", "]"));
        }
        String s = o instanceof Typed t ? t.text : o.toString();
        StringBuilder b = new StringBuilder("\"");
        for (char ch : s.toCharArray()) {
            if (ch == '"' || ch == '\\') {
                b.append('\\').append(ch);
            } else if (ch < ' ' || Character.isSurrogate(ch)) {
                b.append(String.format("\\u%04x", (int) ch));
            } else {
                b.append(ch);
            }
        }
        return b.append('"').toString();
    }

    private static String xml(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replaceAll("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F]", "?");
    }

    /** args: test source, class name, folder for the compiled test, folder for the results. */
    public static void main(String[] a) throws Exception {
        java.io.ByteArrayOutputStream err = new java.io.ByteArrayOutputStream();
        int rc = javax.tools.ToolProvider.getSystemJavaCompiler().run(null, null, err, "-encoding", "UTF-8", "-proc:none", "-cp",
                System.getProperty("java.class.path"), "-d", a[2], a[0]);
        Path dir = Path.of(a[3]);
        if (rc != 0) {
            Files.writeString(dir.resolve("result.json"), json(map("compileError", err.toString())));
            System.exit(3);
        }
        String started = LocalDateTime.now().withNano(0).toString();
        List<Object> cases = new ArrayList<>();
        StringBuilder x = new StringBuilder();
        int[] n = new int[2];
        Map<String, Long> at = new LinkedHashMap<>();
        LauncherFactory.create().execute(LauncherDiscoveryRequestBuilder.request().selectors(DiscoverySelectors.selectClass(Class.forName(a[1]))).build(),
                new TestExecutionListener() {
                    @Override
                    public void executionStarted(TestIdentifier t) {
                        at.put(t.getUniqueId(), System.nanoTime());
                    }

                    @Override
                    public void executionFinished(TestIdentifier t, TestExecutionResult r) {
                        if (!t.isTest()) {
                            return;
                        }
                        String id = t.getLegacyReportingName().replaceAll("\\(.*", "");
                        long ms = (System.nanoTime() - at.get(t.getUniqueId())) / 1_000_000;
                        Throwable e = r.getThrowable().orElse(null);
                        Map<String, Object> m = new LinkedHashMap<>();
                        m.put("id", id);
                        m.put("status", r.getStatus().name());
                        m.put("elapsedMs", ms);
                        m.put("error", e == null ? null : cut(String.valueOf(e.getMessage() == null ? e : e.getMessage()), 2000));
                        m.putAll(DONE.getOrDefault(id, Map.of()));
                        cases.add(m);
                        n[0]++;
                        x.append("  <testcase name=\"").append(xml(t.getDisplayName())).append("\" classname=\"").append(xml(a[1])).append("\" time=\"").append(ms / 1000.0).append("\"");
                        if (e == null) {
                            x.append("/>\n");
                        } else {
                            n[1]++;
                            x.append(">\n    <failure message=\"").append(xml(cut(String.valueOf(e.getMessage()), 2000))).append("\" type=\"")
                                    .append(xml(e.getClass().getName())).append("\"/>\n  </testcase>\n");
                        }
                    }
                });
        Files.writeString(dir.resolve("junit.xml"), "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<testsuite name=\"" + xml(a[1]) + "\" tests=\"" + n[0] + "\" failures=\"" + n[1]
                + "\" errors=\"0\" skipped=\"0\" timestamp=\"" + started + "\">\n" + x + "</testsuite>\n");
        String cp = System.getProperty("java.class.path");
        java.util.regex.Matcher v = java.util.regex.Pattern.compile("junit-jupiter-api-([\\w.]+?)\\.jar").matcher(cp);
        Files.writeString(dir.resolve("result.json"), json(map("startedAt", started, "java", System.getProperty("java.version"), "junit", v.find() ? v.group(1) : null, "cases", cases)));
        System.exit(0);
    }
}
