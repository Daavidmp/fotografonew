package com.photographynow.identity.application.port.out;

/** Fabrica tokens de refresco imposibles de adivinar y calcula la huella con la que se guardan. */
public interface RefreshTokenCodec {

    /** Un token nuevo, aleatorio y de un solo uso. */
    String generate();

    /** Huella irreversible del token; es lo único que se guarda y por lo que se busca. */
    String hash(String token);
}
