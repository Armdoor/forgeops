package com.example.demo.servicecatalog;

import com.example.demo.servicecatalog.api.CreateServiceRequest;
import com.example.demo.servicecatalog.api.ServiceController;
import com.example.demo.servicecatalog.api.ServiceResponse;
import com.example.demo.servicecatalog.application.ServiceApplicationService;
import com.example.demo.servicecatalog.application.ServiceNotFoundException;
import com.example.demo.shared.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ServiceControllerTests {

    private ServiceApplicationService service;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        service = Mockito.mock(ServiceApplicationService.class);
        ServiceController controller = new ServiceController(service);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void createsServiceAndReturns201() throws Exception {
        UUID id = UUID.randomUUID();
        ServiceResponse response = new ServiceResponse(
                id,
                "Payments API",
                "payments-api",
                "Handles payments",
                "production",
                "active",
                Instant.now(),
                Instant.now()
        );
        when(service.create(any(CreateServiceRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/services")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Payments API",
                                  "slug": "payments-api",
                                  "description": "Handles payments",
                                  "environment": "production",
                                  "status": "active"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.slug").value("payments-api"));
    }

    @Test
    void rejectsBlankNameWith400() throws Exception {
        mockMvc.perform(post("/api/services")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": " ",
                                  "slug": "payments-api"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void returns404ForUnknownService() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.findById(id)).thenThrow(new ServiceNotFoundException(id));

        mockMvc.perform(get("/api/services/{id}", id))
                .andExpect(status().isNotFound());
    }
}
