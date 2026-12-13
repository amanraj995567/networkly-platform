package com.aman.postservice.client;

import com.aman.postservice.dto.PersonDto;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

// url is empty locally (Eureka load-balancing by name); set CONNECTION_SERVICE_URI in k8s where Eureka is off
@FeignClient(name = "connection-service", url = "${CONNECTION_SERVICE_URI:}", path = "/connections")
public interface ConnectionServiceClient {

    @GetMapping("/core/{userId}/first-degree")
    List<PersonDto> getFirstDegreeConnections(@PathVariable Long userId);

}
