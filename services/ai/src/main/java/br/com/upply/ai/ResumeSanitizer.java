package br.com.upply.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Remove dados de contato e identificação do currículo ANTES de enviar à IA. */
final class ResumeSanitizer {
    private ResumeSanitizer() {}

    private static final Pattern EMAIL = Pattern.compile("[\\w.+%-]+@[\\w-]+(?:\\.[\\w-]+)+");
    private static final Pattern URL = Pattern.compile(
        "(?i)(?:https?://|www\\.)\\S+|\\b(?:linkedin|github|instagram|facebook|twitter|tiktok|behance)\\.com\\S*|\\b(?:wa\\.me|bit\\.ly|t\\.me)/\\S*");
    private static final Pattern PHONE = Pattern.compile("\\+?\\(?\\d[\\d\\s().-]{6,}\\d");
    private static final Pattern YEAR_RANGE = Pattern.compile("^(?:19|20)\\d{2}\\D+(?:19|20)\\d{2}$");
    private static final Pattern BIRTH_PHRASE = Pattern.compile(
        "(?iu)(?:nascid[oa]|data\\s+de\\s+nascimento|nasc\\.?)\\s*(?:em|:)?\\s*(?:\\d{1,2}\\s*(?:de\\s+)?\\p{L}+\\s*(?:de\\s+)?\\d{2,4}|\\d{1,2}[/.-]\\d{1,2}[/.-]\\d{2,4})");
    private static final Pattern DATE_NUM = Pattern.compile(
        "(?<!\\d)(?:0?[1-9]|[12]\\d|3[01])[/.-](?:0?[1-9]|1[0-2])[/.-](?:19|20)?\\d{2}(?!\\d)");
    private static final Set<String> PARTICLES = Set.of("da", "de", "do", "das", "dos", "e", "di", "du");
    private static final Pattern CONTACT_KEY = Pattern.compile(
        "(?i)(?:.*(?:e-?mail|phone|telefone|celular|whats|linkedin|github).*|(?:links?|urls?|website|site|portf[oó]lio|portfolio|cpf|rg|endere[cç]o|address|contato|contact))");

    static JsonNode sanitize(JsonNode resume) {
        JsonNode copy = resume.deepCopy();
        String fullName = null;
        JsonNode personal = copy.get("personal");
        if (personal != null && personal.isObject() && personal.hasNonNull("name") && personal.get("name").isTextual()) {
            fullName = personal.get("name").asText().trim();
        }
        List<String> surnames = new ArrayList<>();
        String first = "";
        if (fullName != null && !fullName.isBlank()) {
            String[] parts = fullName.split("\\s+");
            first = parts[0];
            for (int i = 1; i < parts.length; i++) {
                if (parts[i].length() >= 3 && !PARTICLES.contains(parts[i].toLowerCase(Locale.ROOT))) surnames.add(parts[i]);
            }
        }
        if (copy.get("personal") instanceof ObjectNode pp) {
            pp.remove("city"); // campo unico (cidade/UF): nao enviar localizacao ao Gemini
        }
        clean(copy, fullName, first, surnames, true);
        if (copy.get("personal") instanceof ObjectNode p && fullName != null) p.put("name", first);
        return copy;
    }

    private static void clean(JsonNode node, String fullName, String first, List<String> surnames, boolean isRoot) {
        if (node.isObject()) {
            ObjectNode o = (ObjectNode) node;
            List<String> keys = new ArrayList<>();
            o.fieldNames().forEachRemaining(keys::add);
            for (String k : keys) {
                if (CONTACT_KEY.matcher(k).matches()) {
                    o.remove(k);
                    continue;
                }
                JsonNode v = o.get(k);
                if (v.isTextual()) {
                    o.put(k, text(v.asText(), fullName, first, surnames));
                } else {
                    clean(v, fullName, first, surnames, false);
                }
            }
        } else if (node.isArray()) {
            ArrayNode a = (ArrayNode) node;
            for (int i = 0; i < a.size(); i++) {
                JsonNode v = a.get(i);
                if (v.isTextual()) a.set(i, a.textNode(text(v.asText(), fullName, first, surnames)));
                else clean(v, fullName, first, surnames, false);
            }
        }
    }

    /** Limpa texto livre: e-mail, URL, telefone e nome completo/sobrenome. */
    static String text(String s, String fullName, String first, List<String> surnames) {
        String r = BIRTH_PHRASE.matcher(s).replaceAll("[removido]");
        r = DATE_NUM.matcher(r).replaceAll("[removido]");
        r = EMAIL.matcher(r).replaceAll("[removido]");
        r = URL.matcher(r).replaceAll("[removido]");
        Matcher m = PHONE.matcher(r);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String c = m.group();
            int digits = (int) c.chars().filter(Character::isDigit).count();
            boolean phone = digits >= 10 || (digits >= 8 && !YEAR_RANGE.matcher(c.trim()).matches());
            m.appendReplacement(sb, Matcher.quoteReplacement(phone ? "[removido]" : c));
        }
        m.appendTail(sb);
        r = sb.toString();
        if (fullName != null && !fullName.isBlank()) {
            r = Pattern.compile(Pattern.quote(fullName), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE)
                .matcher(r).replaceAll(Matcher.quoteReplacement(first));
            for (String sn : surnames) {
                r = Pattern.compile("(?<![\\p{L}\\p{N}])" + Pattern.quote(sn) + "(?![\\p{L}\\p{N}])",
                    Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(r).replaceAll("");
            }
        }
        return r;
    }
}
