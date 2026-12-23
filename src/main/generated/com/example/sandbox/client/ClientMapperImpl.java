package com.example.sandbox.client;

import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-12-23T10:05:18+0300",
    comments = "version: 1.6.3, compiler: javac, environment: Java 25.0.2 (Oracle Corporation)"
)
@Component
public class ClientMapperImpl implements ClientMapper {

    @Override
    public ClientResponse toResponse(Client client) {
        if ( client == null ) {
            return null;
        }

        Long id = null;
        String name = null;
        String email = null;
        String phone = null;

        id = client.getId();
        name = client.getName();
        email = client.getEmail();
        phone = client.getPhone();

        ClientResponse clientResponse = new ClientResponse( id, name, email, phone );

        return clientResponse;
    }

    @Override
    public Client toEntity(ClientRequest request) {
        if ( request == null ) {
            return null;
        }

        Client client = new Client();

        client.setName( request.name() );
        client.setEmail( request.email() );
        client.setPhone( request.phone() );

        return client;
    }

    @Override
    public void update(ClientRequest request, Client client) {
        if ( request == null ) {
            return;
        }

        client.setName( request.name() );
        client.setEmail( request.email() );
        client.setPhone( request.phone() );
    }
}
