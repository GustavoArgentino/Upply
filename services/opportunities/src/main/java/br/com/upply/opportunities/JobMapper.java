package br.com.upply.opportunities;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/** Converte vagas cruas do JSearch em {@link Dtos.Job}: sem HTML, só links https seguros, nada inventado. */
final class JobMapper {
    private JobMapper() {}

    static final int SNIPPET_MAX = 600;
    private static final Pattern BLOCKS = Pattern.compile("(?is)<(script|style)\\b.*?</\\1\\s*>");
    private static final Pattern BREAKS = Pattern.compile("(?i)<\\s*(br|/p|/li|/div|/h[1-6])\\b[^>]*>");
    private static final Pattern TAGS = Pattern.compile("(?s)<[^>]*>");
    private static final Pattern NUM_ENT = Pattern.compile("&#(x[0-9a-fA-F]{1,6}|[0-9]{1,7});");
    private static final Pattern WS = Pattern.compile("\\s+");
    private static final Pattern HYBRID = Pattern.compile("\\b(hibrid[oa]|hybrid)\\b");
    private static final Pattern ONSITE = Pattern.compile("\\b(presencial|on-?site|in person)\\b");
    private static final Pattern REMOTE_TXT = Pattern.compile("\\b(remot[oa]|home office|work from home)\\b");
    private static final Pattern APPRENTICE = Pattern.compile("aprendiz|apprentice");
    private static final Pattern INTERN = Pattern.compile("estagi|\\bintern(ship)?\\b");

    /** Texto puro: remove blocos script/style, tags, entidades; colapsa espaços; limita o tamanho. */
    static String plain(String raw, int max) {
        if (raw == null) return "";
        String s = BLOCKS.matcher(raw).replaceAll(" ");
        s = BREAKS.matcher(s).replaceAll(" ");
        s = TAGS.matcher(s).replaceAll(" ");
        s = decode(s);
        s = TAGS.matcher(s).replaceAll(" "); // entidades que decodificaram para tags
        s = s.replace('<', ' ').replace('>', ' ');
        StringBuilder sb = new StringBuilder(s.length());
        s.codePoints().forEach(c -> sb.appendCodePoint(Character.isISOControl(c) ? ' ' : c));
        s = WS.matcher(sb).replaceAll(" ").trim();
        if (s.length() > max) {
            int cut = max - 1;
            if (Character.isHighSurrogate(s.charAt(cut - 1))) cut--;
            s = s.substring(0, cut).stripTrailing() + "…";
        }
        return s;
    }

    private static String decode(String s) {
        var m = NUM_ENT.matcher(s);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String g = m.group(1);
            int cp;
            try {
                cp = g.startsWith("x") ? Integer.parseInt(g.substring(1), 16) : Integer.parseInt(g);
            } catch (NumberFormatException e) {
                cp = ' ';
            }
            String rep = Character.isValidCodePoint(cp) ? new String(Character.toChars(cp)) : " ";
            m.appendReplacement(sb, java.util.regex.Matcher.quoteReplacement(rep));
        }
        m.appendTail(sb);
        return sb.toString().replace("&nbsp;", " ").replace("&lt;", "<").replace("&gt;", ">")
            .replace("&quot;", "\"").replace("&apos;", "'").replace("&amp;", "&");
    }

    static String text(JsonNode n, String field) {
        JsonNode v = n.get(field);
        return v != null && v.isTextual() && !v.asText().isBlank() ? v.asText().trim() : null;
    }

    /** @return null quando a vaga deve ser descartada (sem título ou sem link seguro). */
    static Dtos.Job map(JsonNode j) {
        if (j == null || !j.isObject()) return null;
        String title = plain(text(j, "job_title"), 200);
        if (title.isEmpty()) return null;
        String applyUrl = UrlSafety.safeHttps(text(j, "job_apply_link"));
        if (applyUrl == null && j.path("apply_options").isArray()) {
            for (JsonNode o : j.get("apply_options")) {
                applyUrl = UrlSafety.safeHttps(text(o, "apply_link"));
                if (applyUrl != null) break;
            }
        }
        if (applyUrl == null) return null;

        String id = plain(text(j, "job_uid"), 64);
        if (id.isEmpty()) {
            String jobId = text(j, "job_id");
            id = sha(jobId == null ? applyUrl : jobId);
        }
        String employer = plain(text(j, "employer_name"), 120);
        if (employer.isEmpty()) employer = "Empresa não informada";
        String publisher = plain(text(j, "job_publisher"), 80);
        String descRaw = text(j, "job_description");
        String desc = plain(descRaw, 20000);
        String snippet = plain(desc, SNIPPET_MAX);
        String posted = text(j, "job_posted_at_datetime_utc");
        if (posted == null && j.path("job_posted_at_timestamp").isIntegralNumber()
            && j.get("job_posted_at_timestamp").asLong() > 0) {
            posted = java.time.Instant.ofEpochSecond(j.get("job_posted_at_timestamp").asLong()).toString();
        }
        String postedText = plain(text(j, "job_posted_at"), 60);
        return new Dtos.Job(id, title, employer, UrlSafety.safeHttps(text(j, "employer_logo")), location(j),
            type(j, title, desc), modality(j, title, desc), posted, postedText.isEmpty() ? null : postedText, applyUrl,
            publisher.isEmpty() ? "JSearch" : publisher, snippet, salary(j));
    }

    static List<Dtos.Job> mapAll(JsonNode data, int max) {
        List<Dtos.Job> out = new ArrayList<>();
        Set<String> ids = new LinkedHashSet<>();
        if (data == null || !data.isArray()) return out;
        for (JsonNode j : data) {
            Dtos.Job job = map(j);
            if (job != null && ids.add(job.id())) out.add(job);
        }
        return out;
    }

    private static String location(JsonNode j) {
        String loc = text(j, "job_location");
        if (loc == null) {
            List<String> parts = new ArrayList<>();
            for (String f : new String[] {"job_city", "job_state", "job_country"}) {
                String v = text(j, f);
                if (v != null && !parts.contains(v)) parts.add(v);
            }
            loc = String.join(", ", parts);
        }
        loc = plain(loc, 120);
        return loc.isEmpty() ? "Local não informado" : loc;
    }

    static String norm(String s) {
        return Normalizer.normalize(s == null ? "" : s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT);
    }

    private static String type(JsonNode j, String title, String desc) {
        String t = norm(title);
        Set<String> emp = new LinkedHashSet<>();
        String single = text(j, "job_employment_type");
        if (single != null) emp.add(single.toUpperCase(Locale.ROOT));
        if (j.path("job_employment_types").isArray()) {
            for (JsonNode n : j.get("job_employment_types")) if (n.isTextual()) emp.add(n.asText().toUpperCase(Locale.ROOT));
        }
        boolean empIntern = emp.stream().anyMatch(e -> e.startsWith("INTERN"));
        if (APPRENTICE.matcher(t).find() || norm(desc).contains("jovem aprendiz")) return "apprenticeship";
        if (empIntern || INTERN.matcher(t).find()) return "internship";
        if (emp.stream().anyMatch(e -> e.startsWith("FULL"))) return "full_time";
        if (emp.stream().anyMatch(e -> e.startsWith("PART"))) return "part_time";
        return "other";
    }

    private static String modality(JsonNode j, String title, String desc) {
        if (j.path("job_is_remote").asBoolean(false)) return "remote";
        String ev = norm(title + " " + desc);
        if (HYBRID.matcher(ev).find()) return "hybrid";
        if (ONSITE.matcher(ev).find()) return "onsite";
        if (REMOTE_TXT.matcher(norm(title)).find()) return "remote";
        return "unknown";
    }

    private static String salary(JsonNode j) {
        String s = text(j, "job_salary_string");
        if (s != null) {
            s = plain(s, 80);
            if (!s.isEmpty()) return s;
        }
        BigDecimal min = num(j.get("job_min_salary")), max = num(j.get("job_max_salary"));
        if (min == null && max == null) return null;
        String cur = text(j, "job_salary_currency");
        cur = cur == null ? "" : plain(cur, 5) + " ";
        String range = min != null && max != null && min.compareTo(max) != 0
            ? fmt(min) + " - " + fmt(max) : fmt(min != null ? min : max);
        String per = switch (String.valueOf(text(j, "job_salary_period")).toUpperCase(Locale.ROOT)) {
            case "HOUR" -> " / hora";
            case "DAY" -> " / dia";
            case "WEEK" -> " / semana";
            case "MONTH" -> " / mês";
            case "YEAR" -> " / ano";
            default -> "";
        };
        return cur + range + per;
    }

    private static BigDecimal num(JsonNode n) {
        if (n == null || !n.isNumber() || n.decimalValue().signum() <= 0) return null;
        return n.decimalValue();
    }

    private static String fmt(BigDecimal v) {
        return v.setScale(0, java.math.RoundingMode.HALF_UP).toPlainString();
    }

    private static String sha(String s) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8))).substring(0, 32);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
