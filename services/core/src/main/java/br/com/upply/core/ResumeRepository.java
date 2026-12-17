package br.com.upply.core;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

record Resume(UUID id, String title, String template, String accentColor,
              Map<String, Object> content, OffsetDateTime updatedAt) {}

record ResumeSummary(UUID id, String title, String template, String accentColor, OffsetDateTime updatedAt) {}

@Repository
class ResumeRepository {
    static final int MAX_PER_USER = 5;
    private static final TypeReference<Map<String, Object>> MAP = new TypeReference<>() {};

    private final JdbcClient jdbc;
    private final ObjectMapper mapper;

    ResumeRepository(JdbcClient jdbc, ObjectMapper mapper) {
        this.jdbc = jdbc;
        this.mapper = mapper;
    }

    List<ResumeSummary> list(UUID userId) {
        return jdbc.sql("""
                select id, title, template, accent_color, updated_at from core.resume
                where user_id = :uid order by updated_at desc, id
                """)
            .param("uid", userId)
            .query((rs, i) -> new ResumeSummary(rs.getObject("id", UUID.class), rs.getString("title"),
                rs.getString("template"), rs.getString("accent_color"),
                rs.getObject("updated_at", OffsetDateTime.class)))
            .list();
    }

    /** Todos os currículos completos (com content) do usuário (exportação LGPD). */
    List<Resume> listFull(UUID userId) {
        return jdbc.sql("select * from core.resume where user_id = :uid order by updated_at desc, id")
            .param("uid", userId)
            .query(this::map).list();
    }

    Optional<Resume> find(UUID userId, UUID id) {
        return jdbc.sql("select * from core.resume where id = :id and user_id = :uid")
            .param("id", id).param("uid", userId)
            .query(this::map).optional();
    }

    /** Cria respeitando o limite; empty se o usuário já tem MAX_PER_USER. Serializa por usuário. */
    @Transactional
    Optional<Resume> create(UUID userId, String title, String template, String accent, Map<String, Object> content) {
        jdbc.sql("select id from core.app_user where id = :uid for update").param("uid", userId).query().listOfRows();
        int n = jdbc.sql("select count(*) from core.resume where user_id = :uid")
            .param("uid", userId).query(Integer.class).single();
        if (n >= MAX_PER_USER) {
            return Optional.empty();
        }
        return Optional.of(jdbc.sql("""
                insert into core.resume (user_id, title, template, accent_color, content, updated_at)
                values (:uid, :title, :template, :accent, cast(:content as jsonb), now())
                returning *
                """)
            .param("uid", userId).param("title", title).param("template", template)
            .param("accent", accent).param("content", json(content))
            .query(this::map).single());
    }

    Optional<Resume> update(UUID userId, UUID id, String title, String template, String accent,
                            Map<String, Object> content) {
        return jdbc.sql("""
                update core.resume set title = :title, template = :template, accent_color = :accent,
                    content = cast(:content as jsonb), updated_at = now()
                where id = :id and user_id = :uid
                returning *
                """)
            .param("id", id).param("uid", userId).param("title", title).param("template", template)
            .param("accent", accent).param("content", json(content))
            .query(this::map).optional();
    }

    boolean delete(UUID userId, UUID id) {
        return jdbc.sql("delete from core.resume where id = :id and user_id = :uid")
            .param("id", id).param("uid", userId).update() > 0;
    }

    private String json(Map<String, Object> m) {
        try {
            return mapper.writeValueAsString(m);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException(e);
        }
    }

    private Resume map(ResultSet rs, int i) throws SQLException {
        try {
            return new Resume(rs.getObject("id", UUID.class), rs.getString("title"), rs.getString("template"),
                rs.getString("accent_color"), mapper.readValue(rs.getString("content"), MAP),
                rs.getObject("updated_at", OffsetDateTime.class));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }
}
