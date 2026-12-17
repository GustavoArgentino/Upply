package br.com.upply.ai;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.Test;

class ResumeSanitizerTest {
    final ObjectMapper m = new ObjectMapper();

    @Test
    void removeContatoEMantemPrimeiroNome() throws Exception {
        JsonNode in = m.readTree("""
            {"personal":{"name":"Ana Paula da Silva","email":"a@b.com","phone":"11999998888","city":"SP","links":["http://x.com"]},
             "summary":"Ana Paula da Silva, tel +55 (11) 99999-8888, a.silva@mail.com, instagram.com/anasilva",
             "courses":["Curso 2019-2020","Informática"]}""");
        JsonNode out = ResumeSanitizer.sanitize(in);
        assertThat(out.at("/personal/name").asText()).isEqualTo("Ana");
        assertThat(out.at("/personal").has("email")).isFalse();
        assertThat(out.at("/personal").has("phone")).isFalse();
        assertThat(out.at("/personal").has("links")).isFalse();
        assertThat(out.at("/personal").has("city")).isFalse();
        String s = out.toString();
        assertThat(s).doesNotContain("Silva").doesNotContain("@").doesNotContain("99999").doesNotContain("instagram");
        assertThat(s).contains("Curso 2019-2020"); // intervalo de anos não é telefone
        assertThat(in.at("/personal/email").asText()).isEqualTo("a@b.com"); // original intacto
    }

    @Test
    void removeDatasDeNascimento() {
        for (String t : new String[] {"Nascido em 05/03/1990, solteiro", "nascida em 5 de março de 1990",
                "Data de nascimento: 05-03-1990", "Nasc. 5.3.90", "tenho 05/03/1990 de idade"}) {
            assertThat(ResumeSanitizer.text(t, null, "", List.of())).doesNotContain("1990").doesNotContain("90");
        }
        assertThat(ResumeSanitizer.text("Curso 2019-2020 e vaga 03/2021", null, "", List.of()))
            .contains("2019-2020").contains("03/2021");
    }

    @Test
    void textoLivreSemNome() {
        assertThat(ResumeSanitizer.text("fale em 3333-4444 ou https://x.io/a", null, "", List.of()))
            .doesNotContain("3333").doesNotContain("https");
    }
}
