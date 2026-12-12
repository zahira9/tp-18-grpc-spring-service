package ma.projet.grpc;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import ma.projet.grpc.stubs.Compte;
import ma.projet.grpc.stubs.CompteRequest;
import ma.projet.grpc.stubs.CompteServiceGrpc;
import ma.projet.grpc.stubs.GetAllComptesRequest;
import ma.projet.grpc.stubs.GetAllComptesResponse;
import ma.projet.grpc.stubs.GetTotalSoldeRequest;
import ma.projet.grpc.stubs.GetTotalSoldeResponse;
import ma.projet.grpc.stubs.SaveCompteRequest;
import ma.projet.grpc.stubs.SaveCompteResponse;
import ma.projet.grpc.stubs.TypeCompte;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;

class CompteServiceIntegrationTest {
    @Test
    void saveAndReadCompte() {
        ConfigurableApplicationContext context = SpringApplication.run(
                GrpcSpringApplication.class,
                "--grpc.server.port=9090",
                "--spring.main.web-application-type=none");
        ManagedChannel channel = ManagedChannelBuilder
                .forAddress("localhost", 9090)
                .usePlaintext()
                .build();

        try {
            CompteServiceGrpc.CompteServiceBlockingStub stub =
                    CompteServiceGrpc.newBlockingStub(channel);

            SaveCompteResponse saved = stub.saveCompte(SaveCompteRequest.newBuilder()
                    .setCompte(CompteRequest.newBuilder()
                            .setSolde(1250.50f)
                            .setDateCreation("2026-12-12")
                            .setType(TypeCompte.COURANT)
                            .build())
                    .build());

            Compte compte = saved.getCompte();
            assertThat(compte.getId()).isNotBlank();
            assertThat(compte.getSolde()).isEqualTo(1250.50f);
            assertThat(compte.getType()).isEqualTo(TypeCompte.COURANT);

            GetAllComptesResponse all = stub.allComptes(GetAllComptesRequest.getDefaultInstance());
            assertThat(all.getComptesList()).anyMatch(c -> c.getId().equals(compte.getId()));

            GetTotalSoldeResponse totals = stub.totalSolde(GetTotalSoldeRequest.getDefaultInstance());
            assertThat(totals.getStats().getCount()).isGreaterThanOrEqualTo(1);
            assertThat(totals.getStats().getSum()).isGreaterThanOrEqualTo(1250.50f);
        } finally {
            channel.shutdownNow();
            context.close();
        }
    }
}
