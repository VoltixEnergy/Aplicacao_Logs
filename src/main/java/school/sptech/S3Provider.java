package school.sptech;

import software.amazon.awssdk.auth.credentials.AwsSessionCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

public class S3Provider {
    private final AwsSessionCredentials credentials;

    public S3Provider() {
        // Se você está usando AWS Academy ou um laboratório com credenciais temporárias,
        // tem que usar session credentials
        this.credentials = AwsSessionCredentials.create(
                "ASIA3T5WAUGRATESFHI4", // LEMBRAR DE MUDAR A ACCESS KEY, MUDA TODA VEZ QUE INICIA O LABORATORIO
                "c4TxtXnOGbP/+9cUCIBmNn8kmWUsZWndosN0vHy4", // LEMBRAR DE MUDAR A SECRET KEY, MUDA TODA VEZ QUE INICIA O LABORATORIO
                "IQoJb3JpZ2luX2VjEM7//////////wEaCXVzLXdlc3QtMiJHMEUCIE3DuAre4gS5kSBUdBIqNC89j3FdQdV1j2jbovup7HXHAiEA7GJ0dia8QT7gEmPBkUYHQEp5WvB3QNqnGv+ENZs5nhYqvQIIl///////////ARAAGgw3OTg3MDg3NjkxODYiDDMaVmQ+9x++70MHJiqRAgcVDHsR4XaV3pRNhzmsmd8nwIcl9+Xw4bslqmNqI3nsCRflvduFsjZ8wXjqJHiJld61lNjTNSooqAesKyUez4yrr4P7Ahy8XhCLhv9FoY49pJVv++XGuvKo3Y7RPtmfVR7KFrJb9UmOeWRmbkLnPCYXQkep1mXCbb2FZaIVNzuB4LNTgc2Znj6RvPoGvvfqN+OUzbsWhAHw6rj1bL+Bh3Ji59HyZxGdmKIb4mWnP1frjFskBgai5Rrz8LfoqN3lw1FAVBRnJR2UQ0H3x01re7vHpT3mr98NCgPG5sJ8t8Z6PPw5tuELr0NEuMKdZy9NccdWSoGM4ZcL4ti+5dKYh4+QLv6ccGv5MmcdMe7Zqrdt6jDQz6fXBjqdASf27ORRUIOa1cFwQi0OD8C8QoRZ0Jw0M+dDNxrfixoWm6LEwX4sFmN4aWhAbcjRx17AAyblkjPK2xFyoPbFmOFvzzHSsZv99nFzkdKVpm4C0dF8BeXA17Ub18Hm4eQSSetMFMuZSTMbSG7AYroctvoxOVwW2aGhxND+0vI20SPqTz8TMefQcZRITsuNxEBqHkex1zosZkdNIFf62Bw=" // LEMBRAR DE MUDAR O SESSION TOKEN, MUDA TODA VEZ QUE INICIA O LABORATORIO
        );
    }

    public S3Client getS3Client() {
        return S3Client.builder()
                .region(Region.US_EAST_1)
                .credentialsProvider(StaticCredentialsProvider.create(credentials))
                .build();
    }
}
