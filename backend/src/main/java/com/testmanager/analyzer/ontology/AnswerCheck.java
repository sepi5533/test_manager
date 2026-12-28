package com.testmanager.analyzer.ontology;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.testmanager.analyzer.ontology.AnswerFacts.Fact;

/**
 * Checks what the AI wrote against the fact it cites (docs/ontology 09, 6장 AV-02–06). One sentence puts one fact into words: a small model
 * that joins several mixes up which number belongs to what. A sentence that says more or something else is left out: a number, a name of
 * code or a grade the fact does not have, a guess or a reason, or that there is nothing when the conclusion does not say so.
 */
final class AnswerCheck {

    record Claim(String text, Fact fact) {
    }

    record Dropped(String text, String rule, String why) {
    }

    record Result(List<Claim> kept, List<Dropped> dropped) {
    }

    private static final Pattern NUMBER = Pattern.compile("(\\d+(?:,\\d{3})*)\\s*(순위|회|차|%)?");
    private static final Pattern CODE = Pattern.compile("(?:[A-Za-z_/]|\\{[^}\\s]*})(?:[\\w./*#$-]|\\{[^}\\s]*})*[\\w}*]|[A-Za-z]");
    private static final Pattern NAME = Pattern.compile("\\S*[A-Za-z_/{][\\w./{}*#$:|()-]*\\d[\\w./{}*#$:|()-]*");
    private static final Pattern WORD = Pattern.compile("[A-Za-z]+|\\p{IsHangul}+(?:·\\p{IsHangul}+)*");
    private static final Pattern NOT = Pattern.compile("없|않|못|아니|불가");
    /** What the facts never say: that something may be, or why. */
    private static final Pattern GUESS = Pattern.compile("\\S 수 (?:있|없)|때문|따라서|그러므로|므로|[낮높]아|의존|것 같|아마|예상|추정|결과적으로|일으[키켜킨킵]|유발|발생시|전부|항상|모두 (?:성공|실패|정상|완료)|이 (?:API|SQL|화면|테이블)|에도? 영향을 받");
    /** The verb at the end says that something is not. */
    private static final Pattern VERDICT = Pattern.compile("(\\S*\\s?(?:없|않|못))[가-힣]*[.!]?$");
    private static final Set<String> TERMS = Set.of("HTTP", "ID");
    private static final Pattern NOTHING = Pattern.compile("(?:영향|문제|결함|누락|위험|리스크|공백|이상|변경|대상|화면|규칙|요구사항|흐름|호출)[이가은는을를도의]*\\s*(?:전혀\\s*|더\\s*)?(?:없|존재하지 않|발견되지 않|나타나지 않)|안전하|영향[을를]?\\s*(?:주지|받지|미치지)\\s*않");
    private static final Pattern SURE = Pattern.compile("확실(?!하지|치)|확정(?!\\s*(?:전|되지|하지|이 아))|틀림없|반드시");
    private static final Pattern CONFIDENCE = Pattern.compile("신뢰도[가는은도]?\\s*(높|보통|낮)");
    private static final Pattern GRADE = Pattern.compile("(영향 등급|리스크|영향도|발생 가능성|위험도)[은는이가도]?\\s*([A-DHML])(?![A-Za-z])");
    private static final Pattern HAN = Pattern.compile("\\p{IsHan}");
    private static final Pattern HANGUL = Pattern.compile("\\p{IsHangul}");
    private static final Map<String, String> CONF = Map.of("높", "HIGH", "보통", "MEDIUM", "낮", "LOW");

    private AnswerCheck() {
    }

    /** claims: [{text, refs}] as the AI gave them. */
    static Result check(AnswerFacts answer, List<?> claims) {
        List<Claim> kept = new ArrayList<>();
        List<Dropped> dropped = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (Object o : claims) {
            if (!(o instanceof Map<?, ?> c) || !(c.get("text") instanceof String t) || t.isBlank()) {
                continue;
            }
            String text = t.strip();
            Object id = c.get("ref");
            Fact fact = answer.facts().stream().filter(x -> x.id().equals(id)).findFirst().orElse(null);
            String[] bad = id == null ? new String[] {"AV-02", "인용한 근거가 없음"} : fact == null ? new String[] {"AV-03", "없는 근거를 인용함: " + id} : problem(answer, text, fact);
            if (bad != null) {
                dropped.add(new Dropped(text, bad[0], bad[1]));
            } else if (seen.add(text)) {
                kept.add(new Claim(text, fact));
            }
        }
        return new Result(kept, dropped);
    }

    /** A number with its unit and the words before it, back to the number before. */
    record Amount(String value, String unit, String label, String after) {

        /** Whether this number of a sentence counts what the number of the fact counts: the same last word, the same unit and both or neither "없는". */
        boolean means(Amount fact) {
            if (!unit.equals(fact.unit)) {
                return false;
            }
            List<String> words = WORD.matcher(fact.label).results().map(java.util.regex.MatchResult::group).toList();
            if (words.isEmpty()) {
                return true;
            }
            String last = words.get(words.size() - 1).replaceAll("(은|는|이|가|을|를)$", "");
            boolean before = label.contains(last);
            if (!before && !after.contains(last)) {
                return false;
            }
            return NOT.matcher(before ? label : after).find() == NOT.matcher(fact.label).find();
        }
    }

    static List<Amount> amounts(String s) {
        // digits inside a name count nothing
        String t = NAME.matcher(s).replaceAll(" ");
        List<java.util.regex.MatchResult> l = NUMBER.matcher(t).results().toList();
        List<Amount> out = new ArrayList<>();
        for (int i = 0; i < l.size(); i++) {
            java.util.regex.MatchResult m = l.get(i);
            out.add(new Amount(m.group(1).replace(",", ""), m.group(2) == null ? "" : m.group(2), t.substring(i == 0 ? 0 : l.get(i - 1).end(), m.start()), t.substring(m.end(), i + 1 < l.size() ? l.get(i + 1).start() : t.length())));
        }
        return out;
    }

    private static String[] problem(AnswerFacts answer, String text, Fact fact) {
        if (!HANGUL.matcher(text).find() || HAN.matcher(text).find()) {
            return new String[] {"AV-01", "한국어 문장이 아님"};
        }
        String source = fact.text();
        String upper = source.toUpperCase(Locale.ROOT);
        // names first, so that a digit inside one is not taken for a number
        Matcher m = CODE.matcher(text);
        while (m.find()) {
            String name = m.group();
            boolean letter = name.length() == 1;
            if (letter ? !Pattern.compile("(?<![A-Za-z0-9_])" + name + "(?![A-Za-z0-9_])").matcher(source).find() : !TERMS.contains(name.toUpperCase(Locale.ROOT)) && !upper.contains(name.toUpperCase(Locale.ROOT))) {
                return new String[] {letter ? "AV-04" : "AV-03", "근거에 없는 " + (letter ? "등급: " : "이름: ") + name};
            }
        }
        List<Amount> have = amounts(source);
        List<Amount> said = amounts(text);
        for (Amount x : said) {
            List<Amount> same = have.stream().filter(h -> h.value().equals(x.value())).toList();
            if (same.isEmpty()) {
                return new String[] {"AV-03", "근거에 없는 숫자: " + x.value()};
            }
            if (same.stream().noneMatch(x::means)) {
                return new String[] {"AV-03", "숫자 " + x.value() + "이(가) 근거와 다른 것을 가리킴"};
            }
        }
        if (fact.key() == null && said.isEmpty() && !have.isEmpty()) {
            return new String[] {"AV-02", "근거의 건수를 옮기지 않음"};
        }
        if (fact.key() != null && CODE.matcher(source).results().map(java.util.regex.MatchResult::group).filter(c -> c.length() > 3).noneMatch(text::contains) && source.matches("(?s).*[A-Za-z_/]{4,}.*")) {
            return new String[] {"AV-02", "무엇에 대한 말인지 이름이 없음"};
        }
        if (text.contains("읽") && !source.contains("읽")) {
            return new String[] {"AV-03", "근거에 없는 동작: 읽기"};
        }
        Matcher guess = GUESS.matcher(text);
        while (guess.find()) {
            if (!source.contains(guess.group().strip())) {
                return new String[] {"AV-04", "근거에 없는 추측이나 이유: " + guess.group().strip()};
            }
        }
        Matcher conf = CONFIDENCE.matcher(text);
        while (conf.find()) {
            String want = CONF.get(conf.group(1));
            if (!want.equals(fact.confidence())) {
                return new String[] {"AV-04", "근거의 신뢰도와 다름"};
            }
        }
        Matcher grade = GRADE.matcher(text);
        while (grade.find()) {
            if (!source.replace(":", "").contains(grade.group(1) + " " + grade.group(2))) {
                return new String[] {"AV-04", "근거와 다른 등급: " + grade.group(1) + " " + grade.group(2)};
            }
        }
        Matcher none = NOTHING.matcher(text);
        Matcher verdict = VERDICT.matcher(text);
        boolean says = none.find() && !source.contains(none.group()) || verdict.find() && !source.contains(verdict.group(1)) && !VERDICT.matcher(source).find();
        // "재실행 대상 없음" lets one say that there is nothing to run again, and nothing else
        String about = answer.conclusion() != null && answer.conclusion().endsWith(" 없음") ? answer.conclusion().substring(0, answer.conclusion().length() - 3) : null;
        if (says && !answer.negative() && (about == null || !text.contains(about))) {
            return new String[] {"AV-06", "결론이 '" + answer.conclusion() + "'인데 없다고 말함"};
        }
        if ("판단 불가".equals(answer.conclusion()) && said.stream().anyMatch(x -> x.value().equals("0")) && !text.contains("확인된") && !text.contains("확실")) {
            return new String[] {"AV-06", "판단 불가인데 0건이라고만 말함"};
        }
        if (fact.candidate() && SURE.matcher(text).find()) {
            return new String[] {"AV-04", "확정되지 않은 후보를 확실하다고 말함"};
        }
        return null;
    }
}
