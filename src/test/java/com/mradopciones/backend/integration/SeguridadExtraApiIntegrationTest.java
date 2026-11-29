package com.mradopciones.backend.integration;

import com.mradopciones.backend.configurations.SecurityHeadersFilter;
import com.mradopciones.backend.entities.Rol;
import com.mradopciones.backend.entities.Usuario;
import com.mradopciones.backend.services.JWTService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** SEG | Integración | Tokens alterados/expirados, registro como ADMIN, fotos en BD y encabezados. */
class SeguridadExtraApiIntegrationTest extends ApiIntegrationBase {

    @Autowired private SecurityHeadersFilter securityHeadersFilter;

    private static final String SECRETO = "clave-de-pruebas-con-mas-de-32-caracteres-123";

    @Test
    void tokenConFirmaAlterada_401() throws Exception {
        registrar("ana", "ADOPTANTE");
        String t = token("ana");
        String alterado = t.substring(0, t.length() - 2) + (t.endsWith("A") ? "BB" : "AA");

        mockMvc.perform(get("/api/auth/me").header(AUTH, bearer(alterado)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenExpirado_401() throws Exception {
        Usuario u = new Usuario();
        u.setId(1L);
        u.setUsername("ana");
        u.setRol(Rol.ADOPTANTE);
        String expirado = new JWTService(SECRETO, -1000).generarToken(u);

        mockMvc.perform(get("/api/auth/me").header(AUTH, bearer(expirado)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adoptante_noPuedePublicarMascotas_403() throws Exception {
        registrar("ana", "ADOPTANTE");
        mockMvc.perform(post("/api/mascotas").header(AUTH, bearer(token("ana")))
                        .contentType(MediaType.APPLICATION_JSON).content(mascotaJson(3)))
                .andExpect(status().isForbidden());
    }

    @Test
    void registroComoAdmin_403() throws Exception {
        String json = """
            {"username":"hacker","correo":"hacker@mail.com","contrasena":"Clave1234","rol":"ADMIN"}
            """;
        mockMvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isForbidden());
    }

    @Test
    void subirArchivoQueNoEsImagen_400() throws Exception {
        registrar("dona", "DONANTE");
        mockMvc.perform(multipart("/api/uploads/pets")
                        .file(new MockMultipartFile("file", "a.txt", "text/plain", "hola".getBytes()))
                        .header(AUTH, bearer(token("dona"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void fotoSubida_seGuardaEnBD_ySeSirvePublica() throws Exception {
        registrar("dona", "DONANTE");
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', 1, 2, 3};

        String resp = mockMvc.perform(multipart("/api/uploads/pets")
                        .file(new MockMultipartFile("file", "a.png", "image/png", png))
                        .header(AUTH, bearer(token("dona"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value(startsWith("/api/imagenes/")))
                .andReturn().getResponse().getContentAsString();
        String url = JsonPath.read(resp, "$.url");

        mockMvc.perform(get(url))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andExpect(content().bytes(png))
                .andExpect(header().string("Cache-Control", startsWith("max-age=")));
    }

    @Test
    void imagenInexistente_404() throws Exception {
        mockMvc.perform(get("/api/imagenes/no-existe.png")).andExpect(status().isNotFound());
    }

    @Test
    void healthCheck_publico_UP() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void respuestasIncluyenEncabezadosDeSeguridad() throws Exception {
        // MockMvc no aplica filtros de servlet por defecto: se agrega el filtro explícitamente
        var conFiltro = MockMvcBuilders.webAppContextSetup(contexto).addFilters(securityHeadersFilter).build();
        conFiltro.perform(get("/api/mascotas"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"));
    }
}
