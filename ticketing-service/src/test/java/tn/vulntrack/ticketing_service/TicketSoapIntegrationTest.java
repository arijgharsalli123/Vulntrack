package tn.vulntrack.ticketing_service;

import static org.springframework.ws.test.server.RequestCreators.withPayload;
import static org.springframework.ws.test.server.ResponseMatchers.noFault;
import static org.springframework.ws.test.server.ResponseMatchers.xpath;


import java.util.Map;


import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.ws.test.server.MockWebServiceClient;
import org.springframework.xml.transform.StringSource;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:ticketsoaptest",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
class TicketSoapIntegrationTest {

    private static final Map<String, String> NS = Map.of("t", "http://vulntrack.tn/ticketing");

    @Autowired
    ApplicationContext context;

    MockWebServiceClient client;

    @BeforeEach
    void setUp() {
        client = MockWebServiceClient.createClient(context);
    }

    private static StringSource createRequest(String severity) {
        return new StringSource(
                "<t:CreateTicketRequest xmlns:t=\"http://vulntrack.tn/ticketing\">"
                + "<t:vulnerabilityId>vuln-001</t:vulnerabilityId>"
                + "<t:title>Critical flaw on web-server-01</t:title>"
                + "<t:severity>" + severity + "</t:severity>"
                + "<t:assetName>web-server-01</t:assetName>"
                + "</t:CreateTicketRequest>");
    }

    @Test
    void createTicketForCriticalReturnsAnOpenTicket() {
        client.sendRequest(withPayload(createRequest("CRITICAL")))
                .andExpect(noFault())
                .andExpect(xpath("/t:CreateTicketResponse/t:status", NS).evaluatesTo("OPEN"))
                .andExpect(xpath("boolean(/t:CreateTicketResponse/t:ticketId)", NS).evaluatesTo(true));
    }

    @Test
    void lowSeverityIsRejectedWithAFault() {
        client.sendRequest(withPayload(createRequest("LOW")))
                .andExpect(xpath("contains(string(//*[local-name()='faultcode']), 'InvalidSeverity')", NS).evaluatesTo(true));
    }

    @Test
    void unknownTicketIsRejectedWithAFault() {
        client.sendRequest(withPayload(new StringSource(
                "<t:GetTicketStatusRequest xmlns:t=\"http://vulntrack.tn/ticketing\">"
                + "<t:ticketId>TCK-does-not-exist</t:ticketId>"
                + "</t:GetTicketStatusRequest>")))
                .andExpect(xpath("contains(string(//*[local-name()='faultcode']), 'TicketNotFound')", NS).evaluatesTo(true));
    }
}