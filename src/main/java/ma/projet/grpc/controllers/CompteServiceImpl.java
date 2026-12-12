package ma.projet.grpc.controllers;

import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import ma.projet.grpc.services.CompteService;
import ma.projet.grpc.stubs.Compte;
import ma.projet.grpc.stubs.CompteRequest;
import ma.projet.grpc.stubs.CompteServiceGrpc;
import ma.projet.grpc.stubs.GetAllComptesRequest;
import ma.projet.grpc.stubs.GetAllComptesResponse;
import ma.projet.grpc.stubs.GetCompteByIdRequest;
import ma.projet.grpc.stubs.GetCompteByIdResponse;
import ma.projet.grpc.stubs.GetTotalSoldeRequest;
import ma.projet.grpc.stubs.GetTotalSoldeResponse;
import ma.projet.grpc.stubs.SaveCompteRequest;
import ma.projet.grpc.stubs.SaveCompteResponse;
import ma.projet.grpc.stubs.SoldeStats;
import ma.projet.grpc.stubs.TypeCompte;
import net.devh.boot.grpc.server.service.GrpcService;

import java.util.List;

@GrpcService
public class CompteServiceImpl extends CompteServiceGrpc.CompteServiceImplBase {
    private final CompteService compteService;

    public CompteServiceImpl(CompteService compteService) {
        this.compteService = compteService;
    }

    @Override
    public void allComptes(GetAllComptesRequest request,
                           StreamObserver<GetAllComptesResponse> responseObserver) {
        List<Compte> comptes = compteService.findAllComptes().stream()
                .map(this::toGrpcCompte)
                .toList();

        responseObserver.onNext(GetAllComptesResponse.newBuilder()
                .addAllComptes(comptes)
                .build());
        responseObserver.onCompleted();
    }

    @Override
    public void compteById(GetCompteByIdRequest request,
                           StreamObserver<GetCompteByIdResponse> responseObserver) {
        ma.projet.grpc.entities.Compte entity = compteService.findCompteById(request.getId());
        if (entity == null) {
            responseObserver.onError(Status.NOT_FOUND
                    .withDescription("Compte non trouvé")
                    .asRuntimeException());
            return;
        }

        responseObserver.onNext(GetCompteByIdResponse.newBuilder()
                .setCompte(toGrpcCompte(entity))
                .build());
        responseObserver.onCompleted();
    }

    @Override
    public void totalSolde(GetTotalSoldeRequest request,
                           StreamObserver<GetTotalSoldeResponse> responseObserver) {
        List<ma.projet.grpc.entities.Compte> comptes = compteService.findAllComptes();
        int count = comptes.size();
        float sum = (float) comptes.stream()
                .mapToDouble(ma.projet.grpc.entities.Compte::getSolde)
                .sum();
        float average = count == 0 ? 0 : sum / count;

        SoldeStats stats = SoldeStats.newBuilder()
                .setCount(count)
                .setSum(sum)
                .setAverage(average)
                .build();

        responseObserver.onNext(GetTotalSoldeResponse.newBuilder()
                .setStats(stats)
                .build());
        responseObserver.onCompleted();
    }

    @Override
    public void saveCompte(SaveCompteRequest request,
                           StreamObserver<SaveCompteResponse> responseObserver) {
        CompteRequest compteRequest = request.getCompte();
        ma.projet.grpc.entities.Compte entity = new ma.projet.grpc.entities.Compte();
        entity.setSolde(compteRequest.getSolde());
        entity.setDateCreation(compteRequest.getDateCreation());
        entity.setType(compteRequest.getType().name());

        ma.projet.grpc.entities.Compte saved = compteService.saveCompte(entity);

        responseObserver.onNext(SaveCompteResponse.newBuilder()
                .setCompte(toGrpcCompte(saved))
                .build());
        responseObserver.onCompleted();
    }

    private Compte toGrpcCompte(ma.projet.grpc.entities.Compte entity) {
        return Compte.newBuilder()
                .setId(entity.getId())
                .setSolde(entity.getSolde())
                .setDateCreation(entity.getDateCreation())
                .setType(TypeCompte.valueOf(entity.getType()))
                .build();
    }
}
