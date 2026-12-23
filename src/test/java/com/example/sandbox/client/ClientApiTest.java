package com.example.sandbox.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ClientApiTest {

    private static final String URL = "/api/clients";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ClientRepository repository;

    @BeforeEach
    void cleanUp() {
        repository.deleteAll();
    }

    @Test
    void createsClient() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(json("Ivan", "ivan@example.com")))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Ivan"))
                .andExpect(jsonPath("$.phone").value("+70000000000"));

        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void readsClients() throws Exception {
        Long id = save("Ivan", "ivan@example.com");
        save("Olga", "olga@example.com");

        mvc.perform(get(URL)).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)));
        mvc.perform(get(URL + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ivan@example.com"));
    }

    @Test
    void updatesClient() throws Exception {
        Long id = save("Ivan", "ivan@example.com");

        mvc.perform(put(URL + "/" + id).contentType(MediaType.APPLICATION_JSON).content(json("Petr", "petr@example.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id));

        assertThat(repository.findById(id)).get().extracting(Client::getName).isEqualTo("Petr");
    }

    @Test
    void deletesClient() throws Exception {
        Long id = save("Ivan", "ivan@example.com");

        mvc.perform(delete(URL + "/" + id)).andExpect(status().isNoContent());

        assertThat(repository.existsById(id)).isFalse();
    }

    @Test
    void returnsNotFoundForUnknownClient() throws Exception {
        mvc.perform(get(URL + "/999999")).andExpect(status().isNotFound());
        mvc.perform(delete(URL + "/999999")).andExpect(status().isNotFound());
        mvc.perform(put(URL + "/999999").contentType(MediaType.APPLICATION_JSON).content(json("Ivan", "ivan@example.com")))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsInvalidRequest() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(json("", "not-an-email")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsDuplicateEmailOnCreateAndUpdate() throws Exception {
        save("Ivan", "ivan@example.com");
        Long id = save("Olga", "olga@example.com");
        String duplicate = json("Petr", "ivan@example.com");

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(duplicate))
                .andExpect(status().isConflict());
        mvc.perform(put(URL + "/" + id).contentType(MediaType.APPLICATION_JSON).content(duplicate))
                .andExpect(status().isConflict());
    }

    private Long save(String name, String email) {
        Client client = new Client();
        client.setName(name);
        client.setEmail(email);
        return repository.save(client).getId();
    }

    private static String json(String name, String email) {
        return """
                {"name": "%s", "email": "%s", "phone": "+70000000000"}
                """.formatted(name, email);
    }
}
