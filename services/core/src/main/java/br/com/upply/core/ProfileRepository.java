package br.com.upply.core;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

record Profile(String ageRange, String education, String course, String experience, String selection,
               String hasResume, String resumeKnowledge, String interviewReady, String goal,
               List<String> interests, List<String> seeking, List<String> difficulties,
               List<String> skills, List<String> learnNow,
               Map<String, Object> extra, boolean onboardingCompleted) {

    static Profile empty() {
        return new Profile(null, null, null, null, null, null, null, null, null,
            List.of(), List.of(), List.of(), List.of(), List.of(), Map.of(), false);
    }
}

@Repository
class ProfileRepository {
    private static final TypeReference<Map<String, Object>> MAP = new TypeReference<>() {};

    private final JdbcClient jdbc;
    private final ObjectMapper mapper;

    ProfileRepository(JdbcClient jdbc, ObjectMapper mapper) {
        this.jdbc = jdbc;
        this.mapper = mapper;
    }

    Optional<Profile> findByUserId(UUID userId) {
        return jdbc.sql("select * from core.profile where user_id = :uid")
            .param("uid", userId)
            .query(this::map)
            .optional();
    }

    Profile upsert(UUID userId, Profile p) {
        String extraJson;
        try {
            extraJson = mapper.writeValueAsString(p.extra());
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException(e);
        }
        return jdbc.sql("""
                insert into core.profile (user_id, age_range, education, course, experience, selection,
                    has_resume, resume_knowledge, interview_ready, goal,
                    interests, seeking, difficulties, skills, learn_now, extra, onboarding_completed, updated_at)
                values (:uid, :ageRange, :education, :course, :experience, :selection,
                    :hasResume, :resumeKnowledge, :interviewReady, :goal,
                    cast(:interests as text[]), cast(:seeking as text[]), cast(:difficulties as text[]),
                    cast(:skills as text[]), cast(:learnNow as text[]),
                    cast(:extra as jsonb), :done, now())
                on conflict (user_id) do update set
                    age_range = excluded.age_range, education = excluded.education, course = excluded.course,
                    experience = excluded.experience, selection = excluded.selection,
                    has_resume = excluded.has_resume, resume_knowledge = excluded.resume_knowledge,
                    interview_ready = excluded.interview_ready, goal = excluded.goal,
                    interests = excluded.interests, seeking = excluded.seeking,
                    difficulties = excluded.difficulties, skills = excluded.skills,
                    learn_now = excluded.learn_now, extra = excluded.extra,
                    onboarding_completed = excluded.onboarding_completed, updated_at = now()
                returning *
                """)
            .param("uid", userId)
            .param("ageRange", p.ageRange()).param("education", p.education()).param("course", p.course())
            .param("experience", p.experience()).param("selection", p.selection())
            .param("hasResume", p.hasResume()).param("resumeKnowledge", p.resumeKnowledge())
            .param("interviewReady", p.interviewReady()).param("goal", p.goal())
            .param("interests", p.interests().toArray(new String[0]))
            .param("seeking", p.seeking().toArray(new String[0]))
            .param("difficulties", p.difficulties().toArray(new String[0]))
            .param("skills", p.skills().toArray(new String[0]))
            .param("learnNow", p.learnNow().toArray(new String[0]))
            .param("extra", extraJson)
            .param("done", p.onboardingCompleted())
            .query(this::map)
            .single();
    }

    private Profile map(ResultSet rs, int i) throws SQLException {
        Map<String, Object> extra;
        try {
            extra = mapper.readValue(rs.getString("extra"), MAP);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
        return new Profile(rs.getString("age_range"), rs.getString("education"), rs.getString("course"),
            rs.getString("experience"), rs.getString("selection"), rs.getString("has_resume"),
            rs.getString("resume_knowledge"), rs.getString("interview_ready"), rs.getString("goal"),
            arr(rs, "interests"), arr(rs, "seeking"), arr(rs, "difficulties"), arr(rs, "skills"),
            arr(rs, "learn_now"), extra, rs.getBoolean("onboarding_completed"));
    }

    private static List<String> arr(ResultSet rs, String col) throws SQLException {
        return List.of((String[]) rs.getArray(col).getArray());
    }
}
