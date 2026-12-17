package br.com.upply.core;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

record AppUser(UUID id, String email, String name, String pictureUrl) {}

record UserExport(UUID id, String email, String name, String pictureUrl, OffsetDateTime createdAt) {}

@Repository
class UserRepository {
    private final JdbcClient jdbc;

    UserRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** A foto não é mais armazenada (LGPD): o parâmetro pictureUrl é ignorado e picture_url fica null. */
    AppUser upsert(String googleSub, String email, String name, String pictureUrl) {
        return jdbc.sql("""
                insert into core.app_user (google_sub, email, name, picture_url)
                values (:sub, :email, :name, :pic)
                on conflict (google_sub) do update
                  set email = excluded.email, name = excluded.name, picture_url = excluded.picture_url
                returning id, email, name, picture_url
                """)
            .param("sub", googleSub).param("email", email)
            .param("name", name).param("pic", null, java.sql.Types.VARCHAR)
            .query((rs, i) -> new AppUser(rs.getObject("id", UUID.class), rs.getString("email"),
                rs.getString("name"), rs.getString("picture_url")))
            .single();
    }

    Optional<AppUser> findById(UUID id) {
        return jdbc.sql("select id, email, name, picture_url from core.app_user where id = :id")
            .param("id", id)
            .query((rs, i) -> new AppUser(rs.getObject("id", UUID.class), rs.getString("email"),
                rs.getString("name"), rs.getString("picture_url")))
            .optional();
    }

    Optional<UserExport> findExport(UUID id) {
        return jdbc.sql("select id, email, name, picture_url, created_at from core.app_user where id = :id")
            .param("id", id)
            .query((rs, i) -> new UserExport(rs.getObject("id", UUID.class), rs.getString("email"),
                rs.getString("name"), rs.getString("picture_url"), rs.getObject("created_at", OffsetDateTime.class)))
            .optional();
    }

    /**
     * Exclui o usuário (o cascade remove perfil, currículos, vagas e progresso) e, na mesma transação,
     * confirma que não sobrou linha dele em nenhuma tabela; se sobrou, lança e desfaz. false se não existe.
     */
    @Transactional
    boolean deleteWithAllData(UUID id) {
        if (jdbc.sql("delete from core.app_user where id = :id").param("id", id).update() == 0) {
            return false;
        }
        for (String sql : List.of(
                "select count(*) from core.profile where user_id = :id",
                "select count(*) from core.resume where user_id = :id",
                "select count(*) from core.saved_job where user_id = :id",
                "select count(*) from core.progress_event where user_id = :id",
                "select count(*) from core.app_user where id = :id")) {
            if (jdbc.sql(sql).param("id", id).query(Long.class).single() != 0) {
                throw new IllegalStateException("exclusão de conta incompleta");
            }
        }
        return true;
    }
}
