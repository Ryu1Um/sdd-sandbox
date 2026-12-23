package com.example.sandbox.client;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ClientService {

    private final ClientRepository repository;
    private final ClientMapper mapper;

    public List<ClientResponse> findAll() {
        return repository.findAll(Sort.by("id")).stream()
                .map(mapper::toResponse)
                .toList();
    }

    public ClientResponse findById(Long id) {
        return mapper.toResponse(getClient(id));
    }

    @Transactional
    public ClientResponse create(ClientRequest request) {
        return mapper.toResponse(repository.save(mapper.toEntity(request)));
    }

    @Transactional
    public ClientResponse update(Long id, ClientRequest request) {
        Client client = getClient(id);
        mapper.update(request, client);
        return mapper.toResponse(client);
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(getClient(id));
    }

    private Client getClient(Long id) {
        return repository.findById(id).orElseThrow(() -> new ClientNotFoundException(id));
    }
}
