package in.agriconnect;

import jakarta.servlet.http.*;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("dev")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,properties = "DEMO_MODE=false")
class AccountIT extends IsolatedDatabase {
    @org.springframework.boot.test.web.server.LocalServerPort int port;
    @Autowired JdbcTemplate db;
    @Autowired PasswordEncoder encoder;
    @Autowired in.agriconnect.market.AccountStore accounts;
    @Autowired WebApplicationContext context;
    private final JsonMapper json = new JsonMapper();
    private static final AtomicBoolean shortSession = new AtomicBoolean();

    @TestConfiguration
    static class Expiry {
        @Bean HttpSessionListener testListener() {
            return new HttpSessionListener() {
                @Override public void sessionCreated(HttpSessionEvent event) {
                    if (shortSession.get()) event.getSession().setMaxInactiveInterval(1);
                }
            };
        }
    }

    @Test void registrationWindowIsIndependentOfLoginAndIgnoresSpoofedForwardingHeaders() throws Exception {
        var mvc = org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity()).build();
        String input = body("email",email(),"password",secret(),"confirmation",secret(),"fullName","Test Person","role","CUSTOMER");
        for (int i=0; i<31; i++) {
            mvc.perform(post("/api/v1/auth/register").with(csrf().asHeader())
                .with(req -> {req.setRemoteAddr("192.0.2.3");return req;})
                .header("X-Forwarded-For","192.0.2."+i).contentType("application/json").content(input))
                .andExpect(status().is(i==30 ? 429 : 400));
        }
    }

    @Test void diagnosticsArePrivateAndUseFreshRequestIds() throws Exception {
        var c=account("ADMIN");
        var response=c.raw("GET","/admin/operations",null,false);
        assertEquals(200,response.statusCode());
        assertTrue(json.readTree(response.body()).get("usableBytes").asLong()>0);
        var id=response.headers().firstValue("X-Request-ID").orElseThrow();
        assertNotEquals(id,c.raw("GET","/health",null,false).headers().firstValue("X-Request-ID").orElseThrow());
        account("CUSTOMER").call("GET","/admin/operations",null,403);
    }

    private String link(String email, String purpose) throws Exception {
        var dir=java.nio.file.Path.of("target/mail",SCHEMA);
        try(var files=java.nio.file.Files.list(dir)) {
            for(var file:files.toList()) {
                var text=java.nio.file.Files.readString(file);
                if(text.startsWith("To: "+email+"\n") && text.contains("#"+purpose+"?token=")) {
                    java.nio.file.Files.delete(file);
                    return text.split("token=")[1].strip();
                }
            }
        }
        throw new AssertionError("Missing local message");
    }

    @Test void verificationRequiresPasswordExpiresAndRotates() throws Exception {
        String email=email(), pass=secret();
        var c=anonymous();
        c.call("POST","/auth/register",registration(email,pass,"CUSTOMER"),201);
        String old=link(email,"verify");
        c.call("POST","/auth/resend",body("email",email),202);
        String fresh=link(email,"verify");
        c.call("POST","/auth/verify",body("token",old,"password",pass),400);
        c.call("POST","/auth/verify",body("token",fresh,"password",secret()),400);
        c.call("POST","/auth/verify",body("token",fresh,"password",pass),204);
        c.call("POST","/auth/verify",body("token",fresh,"password",pass),400);
        assertTrue(c.signIn(email,pass).get("emailVerified").asBoolean());
    }

    @Test void resetConsumesOnlyValidLinkAndRevokesAllSessions() throws Exception {
        String email=email(), pass=secret(), next=secret();
        var a=anonymous();
        var b=anonymous();
        a.call("POST","/auth/register",registration(email,pass,"CUSTOMER"),201);
        long id=a.signIn(email,pass).get("id").asLong();
        b.signIn(email,pass);
        var c=anonymous();
        c.call("POST","/auth/forgot",body("email",email),202);
        String expired=link(email,"reset");
        db.update("update account_links set expires_at=now()-interval '1 second' where user_id=?",id);
        c.call("POST","/auth/reset",body("token",expired,"password",next,"confirmation",next),400);
        c.call("POST","/auth/forgot",body("email",email),202);
        String proof=body("token",link(email,"reset"),"password",next,"confirmation",next);
        c.call("POST","/auth/reset",proof,204);
        c.call("POST","/auth/reset",proof,400);
        for (var session:java.util.List.of(a,b)) session.call("GET","/me/profile",null,401);
        c.call("POST","/auth/login",body("email",email,"password",pass),401);
        c.signIn(email,next);
    }

    @Test void recoveryDoesNotRevealUnknownAddressAndLimitsResends() throws Exception {
        var c=anonymous();
        var input=body("email",email());
        for(String route: java.util.List.of("/auth/resend","/auth/forgot")) {
            for(int i=0;i<4;i++) assertNull(c.call("POST",route,input,202));
            c.call("POST",route,input,429);
        }
    }

    @Autowired in.agriconnect.market.AdminFactors factors;
    @Test void secondFactorRequiredAfterEnrollmentWithOneUseRecovery() throws Exception {
        String email=email(),pass=secret();
        long id=accounts.provisionAdmin(email,encoder.encode(pass));
        var c=anonymous();
        c.signIn(email,pass);
        byte[] seed=new java.security.SecureRandom().generateSeed(20);
        long now=System.currentTimeMillis()/30000;
        var codes=factors.enroll(id,seed,in.agriconnect.market.AdminFactors.code(seed,now));
        c.call("GET","/admin/users",null,401);
        c=anonymous();
        c.call("POST","/auth/login",body("email",email,"password",pass),409);
        c.call("GET","/admin/users",null,401);
        String totp=body("email",email,"password",pass,"factor",in.agriconnect.market.AdminFactors.code(seed,now+1));
        c.call("POST","/auth/login",totp,200);
        c=anonymous();
        c.call("POST","/auth/login",totp,401);
        var proof=body("email",email,"password",pass,"factor",codes.getFirst());
        c.call("POST","/auth/login",proof,200);
        anonymous().call("POST","/auth/login",proof,401);
        assertEquals(7,db.queryForObject("select count(*) from recovery_codes where user_id=?",Integer.class,id));
    }

    private String email() { return UUID.randomUUID() + "@test.invalid"; }
    private String secret() { return UUID.randomUUID().toString(); }
    private String body(Object... entries) {
        var data = new java.util.HashMap<String,Object>();
        for (int i=0; i<entries.length; i+=2) data.put((String) entries[i],entries[i+1]);
        return json.writeValueAsString(data);
    }

    private String registration(String email, String password, String role) {
        return body("email",email,"password",password,"confirmation",password,"fullName","Test Person","role",role);
    }

    private SessionClient anonymous() throws Exception {
        var client = new SessionClient(port);
        client.token();
        return client;
    }

    private SessionClient account(String role) throws Exception {
        var who = anonymous();
        String email = email();
        String password = secret();
        if (role.equals("ADMIN")) {
            accounts.provisionAdmin(email,encoder.encode(password));
        } else {
            who.call("POST","/auth/register",registration(email,password,role),201);
        }
        assertEquals(role,who.signIn(email,password).get("role").asText());
        return who;
    }

    private long id(SessionClient who) throws Exception {
        return who.call("GET","/auth/me",null,200).get("id").asLong();
    }

    @Test void customerRegistrationNormalizesAndHashesLongPassword() throws Exception {
        var client = anonymous();
        String email = email();
        String pass = secret() + " phrase " + secret();
        var response = client.call("POST","/auth/register",registration("  " + email.toUpperCase() + " ",pass,"CUSTOMER"),201);
        assertEquals(email,response.get("email").asText());
        assertFalse(response.toString().toLowerCase().contains("password"));
        String hash = db.queryForObject("select password_hash from users where email=?",String.class,email);
        assertNotEquals(pass,hash);
        assertTrue(encoder.matches(pass,hash));
        assertFalse(response.toString().contains(hash));
        client.call("POST","/auth/register",registration(email,secret(),"CUSTOMER"),409);
        assertEquals(response,client.signIn(email,pass));
        assertEquals(response,client.call("GET","/auth/session",null,200));
    }

    @Test void invalidRegistrationAndPrivilegeEscalation() throws Exception {
        var c = anonymous();
        String email = email(), pass = secret();
        for (String request : new String[]{registration(email,pass,"ADMIN"),registration(email,"tiny","FARMER"),
                registration("no-email",pass,"CUSTOMER"),registration(email,pass,"CUSTOMER").replace("Test Person"," "),
                body("fullName","Person","email",email,"role","CUSTOMER","password",pass,"confirmation",secret()),
                registration(email,pass,"CUSTOMER").replace("}",",\"phone\":\"abcd\"}"),
                registration(email,pass,"CUSTOMER").replace("}",",\"enabled\":true}")}) {
            c.call("POST","/auth/register",request,400);
        }
        assertEquals(0,db.queryForObject("select count(*) from users where email=?",Integer.class,email));
    }

    @Test void wrongCredentialsAreGenericAndThrottled() throws Exception {
        var c = anonymous();
        String email = email();
        c.call("POST","/auth/register",registration(email,secret(),"CUSTOMER"),201);
        var invalid = c.call("POST","/auth/login",body("email",email(),"password",secret()),401);
        for (int i=0;i<6;i++) {
            var response = c.call("POST","/auth/login",body("email",email.toUpperCase(),"password",secret()),401);
            assertEquals(invalid.get("detail"),response.get("detail"));
        }
        c.call("POST","/auth/login",body("email",email,"password",secret()),429);
    }

    @Test void loginRotatesCookieAndCsrfLogoutRevokesSession() throws Exception {
        var c = anonymous();
        String email = email(), pass = secret();
        c.call("POST","/auth/register",registration(email,pass,"CUSTOMER"),201);
        String old = c.cookie;
        String oldToken = c.csrf;
        c.signIn(email,pass);
        assertNotEquals(old,c.cookie);
        assertTrue(c.lastCookie.contains("HttpOnly"));
        assertTrue(c.lastCookie.contains("SameSite=Lax"));
        assertFalse(c.lastCookie.contains("; Secure"));
        String token = c.csrf;
        c.csrf = oldToken;
        c.call("POST","/auth/logout",null,403);
        c.csrf = token;
        String loggedIn = c.cookie;
        c.call("POST","/auth/logout",null,204);
        for (String cookie : new String[]{loggedIn,old}) {
            c.cookie = cookie;
            c.call("GET","/auth/me",null,401);
        }
    }

    @Test void expiredSessionLosesAccess() throws Exception {
        shortSession.set(true);
        SessionClient c;
        try { c = account("CUSTOMER"); }
        finally { shortSession.set(false); }
        Thread.sleep(1600);
        c.call("GET","/me/cart",null,401);
    }

    @Test void csrfRequiredEvenForRegistrationAndLogin() throws Exception {
        var mvc = org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity()).build();
        for (var path : new String[]{"register","login","logout"}) {
            mvc.perform(post("/api/v1/auth/" + path)).andExpect(status().isForbidden());
            mvc.perform(post("/api/v1/auth/" + path).with(csrf().useInvalidToken())).andExpect(status().isForbidden());
        }
        mvc.perform(post("/api/v1/auth/register").with(csrf().asHeader()).contentType("application/json")
                .content(registration(email(),secret(),"CUSTOMER"))).andExpect(status().isCreated());
        var c = account("CUSTOMER");
        assertEquals(403,c.raw("DELETE","/me/cart",null,false).statusCode());
    }

    @Test void rolesAndDemoHeadersCannotOverrideIdentity() throws Exception {
        var guest = anonymous();
        guest.demoHeader = "grower-a";
        guest.call("GET","/me/farm",null,401);
        var c = account("CUSTOMER");
        long user = id(c);
        c.demoHeader = "grower-a";
        assertEquals(user,id(c));
        c.call("GET","/me/farm",null,403);
        c.call("GET","/admin/users",null,403);
        c.call("PUT","/me/profile",body("fullName","Name","role","ADMIN"),400);
        var farmer = account("FARMER");
        farmer.call("GET","/me/cart",null,403);
        farmer.call("GET","/admin/metrics",null,403);
    }

    @Test void profileAndPasswordChangesRevokeOtherSessions() throws Exception {
        String email = email(), pass = secret(), next = secret();
        var c = anonymous();
        c.call("POST","/auth/register",registration(email,pass,"CUSTOMER"),201);
        c.signIn(email,pass);
        var second = anonymous();
        second.signIn(email,pass);
        c.call("PUT","/me/profile",body("fullName","Updated","phone","+919876543210"),200);
        assertEquals("Updated",second.call("GET","/me/profile",null,200).get("fullName").asText());
        c.call("PUT","/auth/password",body("currentPassword",secret(),"password",next,"confirmation",next),401);
        c.call("PUT","/auth/password",body("currentPassword",pass,"password",next,"confirmation",next),204);
        c.call("GET","/auth/me",null,401);
        second.call("GET","/auth/me",null,401);
        c.token();
        c.call("POST","/auth/login",body("email",email,"password",pass),401);
        c.signIn(email,next);
    }

    private String address(String pin) {
        return body("recipient","Test Customer","line1","1 Market Road","city","Mysuru","state","Karnataka","pin",pin);
    }

    @Test void addressOwnershipDefaultAndDeletion() throws Exception {
        var c = account("CUSTOMER");
        var other = account("CUSTOMER");
        String path = "/me/addresses";
        c.call("POST",path,address("000000"),400);
        var first = c.call("POST",path,address("570001"),201);
        assertTrue(first.get("primary").asBoolean());
        long next = c.call("POST",path,address("570002"),201).get("id").asLong();
        String row = path + "/" + next;
        other.call("PUT",row,address("570003"),404);
        other.call("PUT",row + "/default",null,404);
        other.call("DELETE",row,null,404);
        c.call("PUT",row,address("570004"),200);
        c.call("PUT",row + "/default",null,200);
        assertTrue(c.call("GET",path,null,200).at("/1/primary").asBoolean());
        c.call("DELETE",row,null,204);
        var remaining = c.call("GET",path,null,200);
        assertEquals(1,remaining.size());
        assertTrue(remaining.at("/0/primary").asBoolean());
    }

    @Test void administratorSearchSuspensionAndReactivation() throws Exception {
        var admin = account("ADMIN");
        var c = account("CUSTOMER");
        long id = id(c);
        String email = c.call("GET","/auth/me",null,200).get("email").asText();
        var result = admin.call("GET","/admin/users?q=" + email + "&role=CUSTOMER&status=ACTIVE&size=1",null,200);
        assertEquals(1,result.get("total").asInt());
        assertEquals(id,result.at("/items/0/id").asLong());
        String path = "/admin/users/" + id + "/status";
        String suspend = body("status","SUSPENDED","reason","Test suspension");
        admin.call("PUT","/admin/users/" + id(admin) + "/status",suspend,403);
        admin.call("PUT",path,suspend,200);
        c.call("GET","/me/cart",null,401);
        admin.call("PUT",path,body("status","ACTIVE","reason","Resolved"),200);
        c.call("GET","/me/cart",null,401);
        assertEquals(2,db.queryForObject("select count(*) from admin_audit where target_id=? and target_type='USER' and actor_id=?",Integer.class,id,id(admin)));
        assertTrue(admin.call("GET","/admin/metrics",null,200).get("accounts").asInt() >= 2);
    }

    @Test void verificationModerationAndDeliverySnapshots() throws Exception {
        var admin = account("ADMIN");
        var farm = account("FARMER");
        var buyer = account("CUSTOMER");
        String verify = "/admin/farmers/" + id(farm) + "/verification";
        var profile = farm.call("GET","/me/farm",null,200);
        assertEquals("PENDING",profile.get("verification").asText());
        String slug = profile.get("slug").asText();
        String farmData = body("farmName","Test Farm","description","Vegetables","city","Mysuru",
                "district","Mysuru","location","Private lane","state","Karnataka","specialties","Beans",
                "contactPreference","EMAIL");
        farm.call("PUT","/me/farm",farmData,200);
        var listing = farm.call("POST","/me/products","""
            {"name":"Test carrots","description":"Fresh","category":"vegetables","unit":"KG","price":50,
             "harvestDate":"2025-01-01","images":[],"initialStock":{"availableQty":4,"lowStockThreshold":1}}
            """,201);
        assertFalse(listing.get("published").asBoolean());
        long product = listing.get("id").asLong();
        String publish = "/me/products/" + product + "/publication";
        String yes = body("published",true);
        farm.call("PUT",publish,yes,403);
        assertEquals(1,farm.call("GET","/me/products",null,200).get("total").asInt());
        buyer.call("GET","/products/" + product,null,404);
        buyer.call("POST","/me/cart/" + product,body("quantity",1),404);
        assertTrue(admin.call("GET","/admin/farmers?status=PENDING",null,200).toString().contains(slug));
        admin.call("PUT",verify,body("decision","APPROVED","reason"," "),400);
        admin.call("PUT",verify,body("decision","REJECTED","reason","Update location"),200);
        assertEquals("REJECTED",farm.call("GET","/me/farm",null,200).get("verification").asText());
        farm.call("PUT",publish,yes,403);
        farm.call("PUT","/me/farm",farmData,200);
        admin.call("PUT",verify,body("decision","APPROVED","reason","Reviewed"),200);
        farm.call("PUT",publish,yes,200);
        var store = buyer.call("GET","/farmers/" + slug,null,200);
        assertFalse(store.has("phone") || store.has("email") || store.has("location") || store.has("reason"));
        buyer.call("GET","/products/" + product,null,200);
        buyer.call("POST","/me/cart/" + product,body("quantity",1),200);
        String moderation = "/admin/products/" + product + "/moderation";
        admin.call("PUT",moderation,body("hidden",true,"reason","Review required"),204);
        farm.call("PUT",publish,yes,403);
        buyer.call("GET","/products/" + product,null,404);
        var address = buyer.call("POST","/me/addresses",address("570001"),201);
        long addressId = address.get("id").asLong();
        String checkout = body("addressId",addressId,"idempotencyKey",UUID.randomUUID());
        buyer.call("POST","/me/orders",checkout,409);
        admin.call("PUT",moderation,body("hidden",false,"reason","Cleared"),204);
        String order = buyer.call("POST","/me/orders",checkout,200).get("id").asText();
        buyer.call("PUT","/me/addresses/" + addressId,address("570002"),200);
        buyer.call("DELETE","/me/addresses/" + addressId,null,204);
        assertEquals("570001",buyer.call("GET","/me/orders/" + order,null,200).at("/delivery/pin").asText());
        assertEquals(4,db.queryForObject("select count(*) from admin_audit where actor_id=? and action<>'PROVISION'",Integer.class,id(admin)));
    }

    @Test void consoleProvisioningIsAuditedAndCannotUpgradeExistingAccounts() throws Exception {
        long admin = id(account("ADMIN"));
        assertEquals(1,db.queryForObject("""
                select count(*) from admin_audit where action='PROVISION' and actor_id=? and target_id=?
                """,Integer.class,admin,admin));
        var buyer = account("CUSTOMER");
        String email = buyer.call("GET","/auth/me",null,200).get("email").asText();
        String hash = encoder.encode(secret());
        assertThrows(in.agriconnect.market.MarketException.class, () -> accounts.provisionAdmin(email,hash));
        buyer.call("GET","/admin/users",null,403);
    }
}
