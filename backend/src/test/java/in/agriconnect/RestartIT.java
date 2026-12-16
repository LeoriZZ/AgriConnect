package in.agriconnect;

import org.junit.jupiter.api.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import static org.junit.jupiter.api.Assertions.*;

@ActiveProfiles("dev")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"DEMO_MODE=true", "spring.application.name=restart-check"})
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class RestartIT extends ApiFixture {
    static long id;
    static String orderId;
    static int count;

    @Test @Order(1)
    @DirtiesContext(methodMode = DirtiesContext.MethodMode.AFTER_METHOD)
    void writeBeforeShutdown() throws Exception {
        call(A,"DELETE",CART,null,204);
        id = create(FARM,"Restart crop","7.75","8");
        count = get(null,"/products").get("total").asInt();
        add(A,id,"2");
        orderId = call(A,"POST",ORDERS,checkout(A),200).get("id").asText();
        add(A,id,"1");
        call(A,"PUT",WISH + "/" + id,null,204);
    }

    @Test @Order(2)
    void newServerAndPoolReadCommittedRowsWithoutReseeding() throws Exception {
        assertEquals(count,get(null,"/products").get("total").asInt());
        assertEquals("Restart crop",product(id).get("name").asText());
        amount("6",product(id).get("availableQty"));
        amount("15.50",get(A,ORDERS + "/" + orderId).get("total"));
        amount("7.75",get(A,CART).get("total"));
        assertTrue(get(A,WISH).toString().contains("Restart crop"));
        assertEquals(8,db.queryForObject("select count(*) from users where email like '%@demo.invalid'",Integer.class));
    }
}
