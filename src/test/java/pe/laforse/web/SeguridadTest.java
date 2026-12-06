package pe.laforse.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import pe.laforse.web.entity.Caso;
import pe.laforse.web.repository.CasoRepository;
import pe.laforse.web.repository.UsuarioRepository;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class SeguridadTest {

    @Autowired private MockMvc mvc;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private CasoRepository casos;
    @Autowired private PasswordEncoder encoder;
    @Autowired private ObjectMapper json;

    @Test
    void paginasPublicasNoPidenLogin() throws Exception {
        for (String ruta : new String[]{"/", "/nosotros", "/servicios", "/herramientas", "/contacto", "/login"}) {
            mvc.perform(get(ruta)).andExpect(status().isOk());
        }
    }

    @Test
    void gestionSinSesionRedirigeAlLogin() throws Exception {
        mvc.perform(get("/casos")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrlPattern("**/login"));
        mvc.perform(get("/usuarios")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    void loginCorrectoEntraALosCasos() throws Exception {
        mvc.perform(formLogin("/login").user("admin").password("Admin2026"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/casos"));
    }

    @Test
    void loginIncorrectoVuelveConError() throws Exception {
        mvc.perform(formLogin("/login").user("admin").password("otra-clave"))
            .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void contrasenasGuardadasConBCrypt() {
        var admin = usuarios.findByUsernameIgnoreCase("admin").orElseThrow();
        assertThat(admin.getPassword()).startsWith("$2a$").isNotEqualTo("Admin2026");
        assertThat(encoder.matches("Admin2026", admin.getPassword())).isTrue();
    }

    @Test
    @WithUserDetails("admin")
    void postSinTokenCsrfEsRechazado() throws Exception {
        Long id = casos.findAll().get(1).getId();
        mvc.perform(post("/casos/" + id + "/eliminar")).andExpect(status().isForbidden());
    }

    @Test
    @WithUserDetails("jramirez")
    void peritoNoEntraAPaginasDeAdministrador() throws Exception {
        for (String ruta : new String[]{"/peritos", "/solicitudes", "/usuarios", "/casos/nuevo"}) {
            mvc.perform(get(ruta)).andExpect(status().isForbidden());
        }
    }

    @Test
    @WithUserDetails("jramirez")
    void peritoSoloVeYEditaSusCasos() throws Exception {
        mvc.perform(get("/casos"))
            .andExpect(status().isOk())
            .andExpect(model().attribute("casos", hasSize(3)))
            .andExpect(model().attribute("casos", everyItem(hasProperty("perito", hasProperty("nombres", is("Jorge Ramírez Salas"))))));

        Caso ajeno = casos.findAll().stream()
            .filter(c -> !c.getPerito().getNombres().startsWith("Jorge")).findFirst().orElseThrow();
        mvc.perform(get("/casos/" + ajeno.getId() + "/editar")).andExpect(status().isForbidden());
        mvc.perform(post("/casos/" + ajeno.getId() + "/eliminar").with(csrf())).andExpect(status().isForbidden());
    }

    private String token(String usuario, String clave) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(usuario, clave)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.tipo").value("Bearer"))
            .andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("token").asText();
    }

    @Test
    void apiSinTokenDevuelve401() throws Exception {
        mvc.perform(get("/api/casos"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.estado").value(401));
    }

    @Test
    void apiLoginConClaveIncorrectaDevuelve401() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"admin\",\"password\":\"mal\"}"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.error").value("Usuario o contraseña incorrectos"));
    }

    @Test
    void apiConTokenValidoResponde() throws Exception {
        String t = token("admin", "Admin2026");
        assertThat(t.split("\\.")).hasSize(3);
        mvc.perform(get("/api/casos").header("Authorization", "Bearer " + t))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(8))));
    }

    @Test
    void apiConTokenAlteradoDevuelve401() throws Exception {
        String t = token("admin", "Admin2026");
        String alterado = t.substring(0, t.length() - 4) + (t.endsWith("AAAA") ? "BBBB" : "AAAA");
        mvc.perform(get("/api/casos").header("Authorization", "Bearer " + alterado))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.error").value("Token inválido o expirado"));
    }

    @Test
    void apiPeritoNoPuedeEliminarYSoloVeSusCasos() throws Exception {
        String t = token("jramirez", "Perito2026");
        mvc.perform(get("/api/casos").header("Authorization", "Bearer " + t))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].perito", everyItem(is("Jorge Ramírez Salas"))));
        List<Caso> todos = casos.findAll();
        mvc.perform(delete("/api/casos/" + todos.get(1).getId()).header("Authorization", "Bearer " + t))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.estado").value(403));
    }
}
