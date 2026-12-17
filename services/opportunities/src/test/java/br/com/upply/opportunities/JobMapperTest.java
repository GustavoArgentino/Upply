package br.com.upply.opportunities;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

class JobMapperTest {
    final ObjectMapper om = new ObjectMapper();

    @Test
    void mapeiaRespostaDeExemplo() throws Exception {
        var data = om.readTree(FakeJSearch.response(FakeJSearch.job("abc", "Dev Java", "https://empresa.com.br/vaga/1"))).get("data").get("jobs");
        var jobs = JobMapper.mapAll(data, 10);
        assertEquals(1, jobs.size());
        var j = jobs.get(0);
        assertEquals("abc", j.id());
        assertEquals("Dev Java", j.title());
        assertEquals("Acme", j.employer());
        assertEquals("https://cdn.acme.com/logo.png", j.logo());
        assertEquals("São Paulo, SP, BR", j.location());
        assertEquals("full_time", j.type());
        assertEquals("onsite", j.modality());
        assertEquals("2026-11-01T10:00:00.000Z", j.postedAt());
        assertEquals("há 2 dias", j.postedText());
        assertEquals("https://empresa.com.br/vaga/1", j.applyUrl());
        assertEquals("LinkedIn", j.source());
        assertEquals("Atuação presencial no time.", j.snippet());
        assertEquals("BRL 3000 - 5000 / mês", j.salary());
    }

    @Test
    void mapeiaAmostraRealDoSearchV2() throws Exception {
        var jobs = JobMapper.mapAll(om.readTree(FakeJSearch.sample()).get("data").get("jobs"), 20);
        assertEquals(3, jobs.size());
        var a = jobs.get(0);
        assertEquals("DPmfDOWm5NdDADx6AAAAAA==", a.id()); // job_uid, não o job_id de ~400 caracteres
        assertEquals("há 17 horas", a.postedText());
        assertNull(a.postedAt());
        assertEquals("ESPRO", a.employer());
        assertEquals("São Paulo, SP", a.location());
        assertEquals("apprenticeship", a.type());
        assertEquals("https://br.trabajo.org/emprego-1215-a0dc6ebfab8d22d10e20f823d4228d67", a.applyUrl());
        assertNull(jobs.get(1).postedText());
        assertEquals("Localiza&Co", jobs.get(1).employer());
        assertEquals("9YoUkJ5Ed778pT5zAAAAAA==", jobs.get(1).id());
        assertTrue(jobs.stream().allMatch(j -> j.id().length() <= 64));
    }

    @Test
    void semJobUidUsaHashCurtoDoJobId() throws Exception {
        String longId = "x".repeat(400);
        var j = JobMapper.map(om.readTree("{\"job_id\":\"" + longId + "\",\"job_title\":\"T\",\"job_apply_link\":\"https://a.com/1\"}"));
        assertEquals(32, j.id().length());
        assertEquals(j.id(), JobMapper.map(om.readTree("{\"job_id\":\"" + longId + "\",\"job_title\":\"T\",\"job_apply_link\":\"https://a.com/2\"}")).id());
    }

    @Test
    void descartaLinksInseguros() throws Exception {
        for (String bad : new String[] {"http://x.com/v", "https://127.0.0.1/v", "https://localhost/v", "https://10.0.0.1/v",
            "https://[::1]/v", "https://2130706433/v", "javascript:alert(1)", "ftp://x.com/v", "https://u:p@x.com/v",
            "https://x.com:8443/v", "//x.com/v", "https://intranet/v", "https://foo.local/v"}) {
            assertNull(UrlSafety.safeHttps(bad), bad);
        }
        assertNotNull(UrlSafety.safeHttps("https://boards.greenhouse.io/acme/jobs/123?x=1"));
        var data = om.readTree(FakeJSearch.response(
            FakeJSearch.job("a", "A", "http://x.com/v"), FakeJSearch.job("b", "B", null),
            FakeJSearch.job("c", "C", "https://10.1.1.1/v"))).get("data").get("jobs");
        assertTrue(JobMapper.mapAll(data, 10).isEmpty());
    }

    @Test
    void usaApplyOptionsQuandoLinkPrincipalInseguro() throws Exception {
        var n = om.readTree("{\"job_id\":\"z\",\"job_title\":\"T\",\"job_apply_link\":\"http://a.com/x\","
            + "\"apply_options\":[{\"apply_link\":\"http://b.com\"},{\"apply_link\":\"https://c.com/ok\"}]}");
        assertEquals("https://c.com/ok", JobMapper.map(n).applyUrl());
    }

    @Test
    void removeHtml() {
        String s = JobMapper.plain("<p>Olá <b>mundo</b></p><script>alert(1)</script><style>a{}</style>&lt;img src=x onerror=y&gt; &amp; &#233;&nbsp;fim", 600);
        assertFalse(s.contains("<") || s.contains(">") || s.contains("alert") || s.contains("a{}"), s);
        assertTrue(s.contains("Olá mundo") && s.contains("& é fim"), s);
        assertEquals("C#", JobMapper.plain("C#", 10));
    }

    @Test
    void snippetLimitadoA600() {
        String s = JobMapper.plain("palavra ".repeat(500), JobMapper.SNIPPET_MAX);
        assertTrue(s.length() <= 600);
        assertTrue(s.endsWith("…"));
    }

    @Test
    void classificaAprendizEEstagio() throws Exception {
        var a = JobMapper.map(om.readTree("{\"job_id\":\"1\",\"job_title\":\"Jovem Aprendiz Administrativo\",\"job_apply_link\":\"https://a.com/1\"}"));
        assertEquals("apprenticeship", a.type());
        var e = JobMapper.map(om.readTree("{\"job_id\":\"2\",\"job_title\":\"Estágio TI\",\"job_apply_link\":\"https://a.com/2\",\"job_is_remote\":true}"));
        assertEquals("internship", e.type());
        assertEquals("remote", e.modality());
        assertNull(e.salary());
    }
}
