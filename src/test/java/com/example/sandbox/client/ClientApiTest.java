package com.example.sandbox.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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

@SpringBootTest
@AutoConfigureMockMvc
class ClientApiTest {

    private static final String URL = "/api/clients";
    private static final String MOSCOW = "г. Москва, ул. Ленина, 1";
    private static final String KAZAN = "г. Казань, ул. Баумана, 5";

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

        mvc.perform(delete(URL + "/" + id)).andExpect(status().isNoContent()).andExpect(content().string(""));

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

    @Test
    void createsClientWithAddress() throws Exception {
        String location = mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content(json("Ivan", "ivan@example.com", MOSCOW)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.address").value(MOSCOW))
                .andReturn().getResponse().getHeader("Location");

        mvc.perform(get(location)).andExpect(status().isOk()).andExpect(jsonPath("$.address").value(MOSCOW));
    }

    @Test
    void allowsSameAddressForDifferentClients() throws Exception {
        save("Ivan", "ivan@example.com", MOSCOW);

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(json("Olga", "olga@example.com", MOSCOW)))
                .andExpect(status().isCreated());

        assertThat(repository.count()).isEqualTo(2);
    }

    @Test
    void updatesAddress() throws Exception {
        Long id = save("Ivan", "ivan@example.com", MOSCOW);

        mvc.perform(put(URL + "/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content(json("Ivan", "ivan@example.com", KAZAN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.address").value(KAZAN));

        mvc.perform(get(URL + "/" + id)).andExpect(status().isOk()).andExpect(jsonPath("$.address").value(KAZAN));
    }

    @Test
    void returnsAddressWhenReadingClient() throws Exception {
        Long id = save("Ivan", "ivan@example.com", MOSCOW);

        mvc.perform(get(URL + "/" + id)).andExpect(status().isOk()).andExpect(jsonPath("$.address").value(MOSCOW));
    }

    @Test
    void returnsOwnAddressForEachClientInList() throws Exception {
        save("Ivan", "ivan@example.com", MOSCOW);
        save("Olga", "olga@example.com", KAZAN);

        mvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].email").value("ivan@example.com"))
                .andExpect(jsonPath("$[0].address").value(MOSCOW))
                .andExpect(jsonPath("$[1].email").value("olga@example.com"))
                .andExpect(jsonPath("$[1].address").value(KAZAN));
    }

    @Test
    void rejectsCreateWithoutAddress() throws Exception {
        assertCreateRejected("""
                {"name": "Ivan", "email": "ivan@example.com", "phone": "+70000000000"}
                """);
    }

    @Test
    void rejectsCreateWithNullAddress() throws Exception {
        assertCreateRejected("""
                {"name": "Ivan", "email": "ivan@example.com", "phone": "+70000000000", "address": null}
                """);
    }

    @Test
    void rejectsCreateWithEmptyAddress() throws Exception {
        assertCreateRejected(json("Ivan", "ivan@example.com", ""));
    }

    @Test
    void rejectsCreateWithBlankAddress() throws Exception {
        assertCreateRejected(json("Ivan", "ivan@example.com", "   "));
    }

    @Test
    void rejectsUpdateWithoutAddress() throws Exception {
        assertUpdateRejected("""
                {"name": "Petr", "email": "petr@example.com", "phone": "+71111111111"}
                """);
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "\"\"", "\"   \""})
    void rejectsUpdateWithEmptyAddress(String address) throws Exception {
        assertUpdateRejected("""
                {"name": "Petr", "email": "petr@example.com", "phone": "+71111111111", "address": %s}
                """.formatted(address));
    }

    @Test
    void acceptsAddressOfMaxLength() throws Exception {
        String address = "а".repeat(500);

        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(json("Ivan", "ivan@example.com", address)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.address").value(address));

        assertThat(repository.findAll()).extracting(Client::getAddress).containsExactly(address);
    }

    @Test
    void rejectsCreateWithTooLongAddress() throws Exception {
        assertCreateRejected(json("Ivan", "ivan@example.com", "а".repeat(501)));
    }

    @Test
    void rejectsUpdateWithTooLongAddress() throws Exception {
        assertUpdateRejected(json("Petr", "petr@example.com", "а".repeat(501)));
    }

    @Test
    void validatesAddressBeforeLookingUpClient() throws Exception {
        mvc.perform(put(URL + "/999999").contentType(MediaType.APPLICATION_JSON)
                        .content(json("Ivan", "ivan@example.com", "")))
                .andExpect(status().isBadRequest());
    }

    private void assertCreateRejected(String body) throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());

        assertThat(repository.count()).isZero();
    }

    private void assertUpdateRejected(String body) throws Exception {
        Long id = save("Ivan", "ivan@example.com", MOSCOW);
        Client before = repository.findById(id).orElseThrow();

        mvc.perform(put(URL + "/" + id).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());

        assertThat(repository.findById(id)).get().usingRecursiveComparison().isEqualTo(before);
    }

    private Long save(String name, String email) {
        return save(name, email, MOSCOW);
    }

    private Long save(String name, String email, String address) {
        Client client = new Client();
        client.setName(name);
        client.setEmail(email);
        client.setAddress(address);
        return repository.save(client).getId();
    }

    private static String json(String name, String email) {
        return json(name, email, MOSCOW);
    }

    private static String json(String name, String email, String address) {
        return """
                {"name": "%s", "email": "%s", "phone": "+70000000000", "address": "%s"}
                """.formatted(name, email, address);
    }
}
