package com.sagant.techtest.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.jayway.jsonpath.JsonPath;
import com.sagant.techtest.domain.Channel;
import com.sagant.techtest.domain.NotificationStatus;
import com.sagant.techtest.persistence.Notification;
import com.sagant.techtest.persistence.NotificationRepository;

import jakarta.transaction.Transactional;

@SpringBootTest(properties = "spring.task.scheduling.enabled=false")
@AutoConfigureMockMvc
@Transactional 
public class NotificationApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private NotificationRepository repository;

    /**
     * Testea que se rechacen pedidos a la API sin X-API-KEY en el header
     * @throws Exception
     */
    @Test
    void rejectsMissingApiKey() throws Exception {
        long before = repository.count();

        mockMvc.perform(post("/api/notifications")
               .contentType(MediaType.APPLICATION_JSON)
               .content(validBody()))
               .andExpect(status().isUnauthorized());

        assertEquals(before, repository.count());
    }

    /**
     * Testea que se rechacen pedidos a la API con una X-API-KEY incorrecta
     * @throws Exception
     */
    @Test
    void rejectWrongApiKey() throws Exception {
        long before = repository.count();

        mockMvc.perform(post("/api/notifications")
               .header("X-Api-Key", "testAPIkey")
               .contentType(MediaType.APPLICATION_JSON)
               .content(validBody()))
               .andExpect(status().isUnauthorized());

        assertEquals(before, repository.count());
    }

    /**
     * Teste que la API retorne un error si el valor de uno de sus campso obligatorios está en blanco
     * (En este caso, Recipient)
     * @throws Exception
     */
    @Test 
    void rejectBlankRecipient() throws Exception {
        long before = repository.count();

        mockMvc.perform(post("/api/notifications")
               .header("X-Api-Key", "testapikey")
               .contentType(MediaType.APPLICATION_JSON)
               .content("""
                    {
                        "recipient": "",
                        "channel": "LOG",
                        "subject": "Prueba sin Recipient",
                        "body": "No se debería generar esta notificación",
                        "priority": "HIGH",
                        "metadata": { "origen": "tests unitarios" }
                    }
                    """))
               .andExpect(status().isBadRequest());

        assertEquals(before, repository.count());
    }

    /**
     * Camino feliz con una notificación tipo LOG correctamente formada
     * @throws Exception
     */
    @Test
    void acceptsValidNotificationAndStoresIt() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/notifications")
                                  .header("X-Api-Key", "testapikey")
                                  .contentType(MediaType.APPLICATION_JSON)
                                  .content(validBody()))
                                  .andExpect(status().isAccepted())
                                  .andExpect(jsonPath("$.status").value("PENDING"))
                                  .andReturn();

        // Validar respuesta retorne el ID de la notificación generada
        String id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");

        // Validar la notificación se haya guardado en la base de datos
        Notification notification = repository.findById(UUID.fromString(id)).orElseThrow(); 

        // Verificar los valores de la notificación luego de que fuera generada correctamente
        assertEquals("user@example.com", notification.getRecipient());
        assertEquals(Channel.LOG, notification.getChannel());
        assertEquals(NotificationStatus.PENDING, notification.getStatus());
        assertTrue(notification.getAttempts() == 0);
    }

    // Función auxiliar para construir el body de la notificación válida
    private String validBody() {
        return """
                {
                  "recipient": "user@example.com",
                  "channel": "LOG",
                  "subject": "Notificación de prueba válida",
                  "body": "Esta es una notificación de prueba válida",
                  "priority": "MEDIUM",
                  "metadata": { "origen": "tests unitarios" }
                }
                """;
    }
}
