package br.com.upply.core;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

record ProgressItem(String kind, String ref, boolean done, Map<String, Object> payload, OffsetDateTime updatedAt) {}

record ProgressEvent(UUID id, String kind, String ref, boolean done, Map<String, Object> payload,
                     OffsetDateTime createdAt) {}

record ProgressExportItem(String kind, String ref, boolean done, Map<String, Object> payload,
                          OffsetDateTime createdAt) {}

/**
 * Eventos append-only. O jsonb guardado é {"done": boolean, "data": {payload livre}},
 * sem alterar a tabela nem a check constraint.
 */
@Repository
class ProgressRepository {
    private static final TypeReference<Map<String, Object>> MAP = new TypeReference<>() {};

    private final JdbcClient jdbc;
    private final ObjectMapper mapper;

    ProgressRepository(JdbcClient jdbc, ObjectMapper mapper) {
        this.jdbc = jdbc;
        this.mapper = mapper;
    }

    /**
     * Anexa respeitando o teto por usuário. Trava a linha do usuário (for update) para serializar
     * inserções concorrentes e conta pelo índice (user_id, ...). Vazio se o teto foi atingido.
     */
    @Transactional
    Optional<ProgressItem> appendLimited(UUID userId, String kind, String ref, boolean done,
                                         Map<String, Object> data, int max) {
        jdbc.sql("select id from core.app_user where id = :uid for update").param("uid", userId)
            .query(UUID.class).optional();
        long n = jdbc.sql("select count(*) from core.progress_event where user_id = :uid")
            .param("uid", userId).query(Long.class).single();
        if (n >= max) {
            return Optional.empty();
        }
        return Optional.of(append(userId, kind, ref, done, data));
    }

    ProgressItem append(UUID userId, String kind, String ref, boolean done, Map<String, Object> data) {
        Map<String, Object> stored = new LinkedHashMap<>();
        stored.put("done", done);
        stored.put("data", data);
        return jdbc.sql("""
                insert into core.progress_event (user_id, kind, ref, payload, created_at)
                values (:uid, :kind, :ref, cast(:payload as jsonb), clock_timestamp())
                returning kind, ref, payload, created_at
                """)
            .param("uid", userId).param("kind", kind).param("ref", ref).param("payload", json(stored))
            .query((rs, i) -> item(rs)).single();
    }

    List<ProgressItem> current(UUID userId) {
        return jdbc.sql("""
                select kind, ref, payload, created_at from (
                    select distinct on (kind, ref) kind, ref, payload, created_at, id
                    from core.progress_event where user_id = :uid
                    order by kind, ref, created_at desc, id desc
                ) t order by created_at desc, id desc
                """)
            .param("uid", userId)
            .query((rs, i) -> item(rs)).list();
    }

    List<ProgressEvent> history(UUID userId, int limit) {
        return jdbc.sql("""
                select id, kind, ref, payload, created_at from core.progress_event
                where user_id = :uid order by created_at desc, id desc limit :limit
                """)
            .param("uid", userId).param("limit", limit)
            .query((rs, i) -> {
                var p = parse(rs);
                return new ProgressEvent(rs.getObject("id", UUID.class), rs.getString("kind"),
                    rs.getString("ref"), done(p), data(p), rs.getObject("created_at", OffsetDateTime.class));
            }).list();
    }

    /** Todos os eventos brutos do usuário, do mais antigo ao mais novo (exportação LGPD). */
    List<ProgressExportItem> all(UUID userId) {
        return jdbc.sql("""
                select kind, ref, payload, created_at from core.progress_event
                where user_id = :uid order by created_at, id
                """)
            .param("uid", userId)
            .query((rs, i) -> {
                var p = parse(rs);
                return new ProgressExportItem(rs.getString("kind"), rs.getString("ref"), done(p), data(p),
                    rs.getObject("created_at", OffsetDateTime.class));
            }).list();
    }

    private ProgressItem item(ResultSet rs) throws SQLException {
        var p = parse(rs);
        return new ProgressItem(rs.getString("kind"), rs.getString("ref"), done(p), data(p),
            rs.getObject("created_at", OffsetDateTime.class));
    }

    private Map<String, Object> parse(ResultSet rs) throws SQLException {
        try {
            return mapper.readValue(rs.getString("payload"), MAP);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean done(Map<String, Object> p) {
        return Boolean.TRUE.equals(p.get("done"));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> data(Map<String, Object> p) {
        return p.get("data") instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
    }

    private String json(Map<String, Object> m) {
        try {
            return mapper.writeValueAsString(m);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException(e);
        }
    }
}
