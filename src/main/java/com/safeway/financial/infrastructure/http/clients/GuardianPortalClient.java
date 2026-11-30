package com.safeway.financial.infrastructure.http.clients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;
import java.util.UUID;

@FeignClient(
        name = "safeway-core",
        contextId = "guardianPortalClient",
        url = "${safeway.core.url:http://localhost:8080}"
)
public interface GuardianPortalClient {

    @GetMapping("/guardian-portal/students")
    List<GuardianStudentResponse> listarMeusAlunos();

    record GuardianStudentResponse(
            UUID studentId,
            String studentName,
            String driverName,
            String driverPixKey
    ) {
    }
}
