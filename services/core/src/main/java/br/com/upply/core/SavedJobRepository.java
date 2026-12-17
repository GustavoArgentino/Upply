package br.com.upply.core;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

record SavedJob(UUID id, String externalId, String title, String company, String location, String url,
                String source, OffsetDateTime savedAt) {}

/** Resultado de salvar: created=false quando o externalId já estava salvo. */
record SaveResult(SavedJob job, boolean created) {}

@Repository
class SavedJobRepository {
    static final int MAX_PER_USER = 100;

    private final JdbcClient jdbc;

    SavedJobRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    List<SavedJob> list(UUID userId) {
        return jdbc.sql("select * from core.saved_job where user_id = :uid order by saved_at desc, id")
            .param("uid", userId)
            .query((rs, i) -> map(rs)).list();
    }

    /** Idempotente por externalId; empty se o usuário já tem MAX_PER_USER. Serializa por usuário. */
    @Transactional
    Optional<SaveResult> save(UUID userId, String externalId, String title, String company, String location,
                              String url, String source) {
        jdbc.sql("select id from core.app_user where id = :uid for update").param("uid", userId).query().listOfRows();
        var existing = jdbc.sql("select * from core.saved_job where user_id = :uid and external_id = :ext")
            .param("uid", userId).param("ext", externalId)
            .query((rs, i) -> map(rs)).optional();
        if (existing.isPresent()) {
            return Optional.of(new SaveResult(existing.get(), false));
        }
        int n = jdbc.sql("select count(*) from core.saved_job where user_id = :uid")
            .param("uid", userId).query(Integer.class).single();
        if (n >= MAX_PER_USER) {
            return Optional.empty();
        }
        var saved = jdbc.sql("""
                insert into core.saved_job (user_id, external_id, title, company, location, url, source)
                values (:uid, :ext, :title, :company, :location, :url, :source)
                returning *
                """)
            .param("uid", userId).param("ext", externalId).param("title", title).param("company", company)
            .param("location", location).param("url", url).param("source", source)
            .query((rs, i) -> map(rs)).single();
        return Optional.of(new SaveResult(saved, true));
    }

    boolean delete(UUID userId, UUID id) {
        return jdbc.sql("delete from core.saved_job where id = :id and user_id = :uid")
            .param("id", id).param("uid", userId).update() > 0;
    }

    private static SavedJob map(ResultSet rs) throws SQLException {
        return new SavedJob(rs.getObject("id", UUID.class), rs.getString("external_id"), rs.getString("title"),
            rs.getString("company"), rs.getString("location"), rs.getString("url"), rs.getString("source"),
            rs.getObject("saved_at", OffsetDateTime.class));
    }
}
