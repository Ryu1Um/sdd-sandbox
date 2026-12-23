package com.example.sandbox.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
class ClientCountryApiTest {

    private static final String URL = "/api/clients";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ClientRepository repository;

    @BeforeEach
    void cleanUp() {
        repository.deleteAll();
    }

    // US1: existing integrations keep working

    @Test
    void createsClientWithoutCountry() throws Exception {
        create(jsonWithoutCountry())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Petr"))
                .andExpect(jsonPath("$.email").value("petr@example.com"))
                .andExpect(jsonPath("$.phone").value("+71111111111"))
                .andExpect(jsonPath("$.country").value(nullValue()));
    }

    @Test
    void keepsCountryWhenUpdateOmitsIt() throws Exception {
        Long id = save("RU");

        update(id, jsonWithoutCountry())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.country").value("RU"));

        assertClient(id, "Petr", "petr@example.com", "+71111111111", "RU");
    }

    @Test
    void keepsCountryEmptyWhenUpdateOmitsIt() throws Exception {
        Long id = save(null);

        update(id, jsonWithoutCountry())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.country").value(nullValue()));

        assertClient(id, "Petr", "petr@example.com", "+71111111111", null);
    }

    // US2: set and see the country

    @Test
    void createsClientWithCountry() throws Exception {
        create(jsonWithCountry("RU"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.country").value("RU"));

        assertThat(repository.findAll()).extracting(Client::getCountry).containsExactly("RU");
    }

    @Test
    void createsClientWithNullCountry() throws Exception {
        create(jsonWithNullCountry())
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.country").value(nullValue()));
    }

    @Test
    void readsClientCountryById() throws Exception {
        Long id = save("RU");

        mvc.perform(get(URL + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.country").value("RU"));
    }

    @Test
    void readsCountryInList() throws Exception {
        save("RU");
        create(jsonWithoutCountry()).andExpect(status().isCreated());

        mvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].country").value("RU"))
                .andExpect(jsonPath("$[1].country").value(nullValue()));
    }

    // US3: change or clear the country

    @Test
    void changesCountry() throws Exception {
        Long id = save("RU");

        update(id, jsonWithCountry("KZ"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.country").value("KZ"));

        mvc.perform(get(URL + "/" + id)).andExpect(jsonPath("$.country").value("KZ"));
    }

    @Test
    void setsCountryOnUpdate() throws Exception {
        Long id = save(null);

        update(id, jsonWithCountry("RU"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.country").value("RU"));

        assertClient(id, "Petr", "petr@example.com", "+71111111111", "RU");
    }

    @Test
    void clearsCountryOnExplicitNull() throws Exception {
        Long id = save("RU");

        update(id, jsonWithNullCountry())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.country").value(nullValue()));

        assertClient(id, "Petr", "petr@example.com", "+71111111111", null);
    }

    @Test
    void returnsNotFoundWhenUpdatingUnknownClientWithCountry() throws Exception {
        update(999999L, jsonWithCountry("RU")).andExpect(status().isNotFound());
    }

    // US4: reject an invalid country

    @ParameterizedTest
    @ValueSource(strings = {"ZZ", "RUS", "ru", "Россия", "", "  ", " RU", "RU "})
    void rejectsInvalidCountryOnCreate(String country) throws Exception {
        create(jsonWithCountry(country)).andExpect(status().isBadRequest());

        assertThat(repository.count()).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {"ZZ", "RUS", "ru", "Россия", "", "  ", " RU", "RU "})
    void rejectsInvalidCountryOnUpdate(String country) throws Exception {
        Long id = save("RU");

        update(id, jsonWithCountry(country)).andExpect(status().isBadRequest());

        assertClient(id, "Ivan", "ivan@example.com", "+70000000000", "RU");
    }

    @ParameterizedTest
    @ValueSource(strings = {"7", "true", "[\"RU\"]", "{\"code\": \"RU\"}"})
    void rejectsNonStringCountry(String country) throws Exception {
        Long id = save("RU");
        String request = json(", \"country\": " + country);

        create(request).andExpect(status().isBadRequest());
        update(id, request).andExpect(status().isBadRequest());

        assertThat(repository.count()).isEqualTo(1);
        assertClient(id, "Ivan", "ivan@example.com", "+70000000000", "RU");
    }

    @Test
    void rejectsInvalidCountryBeforeLookingForClient() throws Exception {
        update(999999L, jsonWithCountry("ZZ")).andExpect(status().isBadRequest());
    }

    @Test
    void rejectsInvalidCountryBeforeCheckingEmail() throws Exception {
        save("RU");
        String request = jsonWithCountry("ZZ").replace("petr@example.com", "ivan@example.com");

        create(request).andExpect(status().isBadRequest());

        assertThat(repository.count()).isEqualTo(1);
    }

    private ResultActions create(String json) throws Exception {
        return mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions update(Long id, String json) throws Exception {
        return mvc.perform(put(URL + "/" + id).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private Long save(String country) {
        Client client = new Client();
        client.setName("Ivan");
        client.setEmail("ivan@example.com");
        client.setPhone("+70000000000");
        client.setCountry(country);
        return repository.save(client).getId();
    }

    private void assertClient(Long id, String name, String email, String phone, String country) {
        assertThat(repository.findById(id)).get()
                .extracting(Client::getName, Client::getEmail, Client::getPhone, Client::getCountry)
                .containsExactly(name, email, phone, country);
    }

    private static String jsonWithoutCountry() {
        return json("");
    }

    private static String jsonWithNullCountry() {
        return json(", \"country\": null");
    }

    private static String jsonWithCountry(String country) {
        return json(", \"country\": \"" + country + "\"");
    }

    private static String json(String countryProperty) {
        return """
                {"name": "Petr", "email": "petr@example.com", "phone": "+71111111111"%s}
                """.formatted(countryProperty);
    }
}
