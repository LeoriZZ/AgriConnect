package in.agriconnect;

import java.util.List;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import static org.junit.jupiter.api.Assertions.*;

@ActiveProfiles("dev")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "DEMO_MODE=true")
class MarketplaceIT extends ApiFixture {
    @BeforeEach void emptyCarts() throws Exception {
        call(A, "DELETE", CART, null, 204);
        call(B, "DELETE", CART, null, 204);
    }

    @Test void migrationsFixturesAndDocs() throws Exception {
        assertEquals(SCHEMA, db.queryForObject("select current_schema()", String.class));
        assertEquals(3, db.queryForObject("select count(*) from flyway_schema_history where success and version in ('1','2','3')", Integer.class));
        assertEquals(36, db.queryForObject("select count(*) from products where description like 'Demo harvest.%'", Integer.class));
        assertEquals(6, get(null, "/categories").size());
        assertEquals(6, db.queryForObject("select count(*) from farmer_profiles", Integer.class));
        var paths = get(null, "/v3/api-docs").get("paths");
        assertTrue(paths.has("/api/v1/products"));
        assertTrue(paths.get("/api/v1/me/orders").get("post").toString().contains("X-CSRF-TOKEN"));
        assertEquals(200, request(null, "GET", "/swagger-ui/index.html", null).statusCode());
    }

    @Test void catalogLifecycleAndOwnership() throws Exception {
        long id = create(FARM, "Tender roots", "12.35", "9");
        var product = product(id);
        assertEquals("Tender roots", product.get("name").asText());
        assertEquals(1, product.get("images").size());
        assertTrue(product.get("available").asBoolean());
        assertTrue(product.hasNonNull("createdAt"));
        call(OTHER, "DELETE", SELL + "/" + id, null, 404);
        call(OTHER, "PUT", SELL + "/" + id, listing("Hijacked","1",null), 404);
        call(FARM, "PUT", SELL + "/" + id, listing("Fresh roots","15.95",null), 200);
        assertEquals("Fresh roots", product(id).get("name").asText());
        amount("15.95", product(id).get("price"));
        amount("9", product(id).get("availableQty"));
        call(FARM, "DELETE", SELL + "/" + id, null, 204);
        call(null, "GET", "/products/" + id, null, 404);
        call(A, "POST", CART + "/" + id, "{\"quantity\":1}", 404);
    }

    @Test void searchFiltersAndPages() throws Exception {
        long first = create(FARM, "ZTest Lettuce", "50", "1");
        long second = create(FARM, "ZTest Courgette", "60", "0");
        create(OTHER, "ZTest Peppers", "55", "3");
        String path = "/products?q=ztesT&category=vegetables&farmer=kolar-valley-farm";
        var result = get(null, path + "&size=1&sort=PRICE_ASC");
        assertEquals(2, result.get("total").asInt());
        assertEquals(first, result.get("items").get(0).get("id").asLong());
        assertEquals(second, get(null, path + "&sort=PRICE_ASC&page=1&size=1").at("/items/0/id").asLong());
        for (String sort : List.of("NEWEST","NAME","PRICE_DESC")) {
            assertEquals(second, get(null, path + "&sort=" + sort).at("/items/0/id").asLong());
        }
        assertEquals(1, get(null, path + "&available=false").get("total").asInt());
        assertEquals(first, get(null, path + "&available=true").at("/items/0/id").asLong());
        assertEquals(1, get(null, path + "&minPrice=51&maxPrice=60").get("total").asInt());
        assertEquals(0, get(null, path + "&maxPrice=10").get("total").asInt());
        assertEquals(1, get(null, "/farmers/cauvery-orchard/products?q=ztest").get("total").asInt());
        assertFalse(get(null, "/farmers/cauvery-orchard").get("demo").asBoolean());
        assertEquals("kolar-valley-farm", get(FARM, "/me/farm").get("slug").asText());
    }

    @Test void rejectsBadInputAndArbitraryIdentities() throws Exception {
        for (String actor : new String[]{null, "1", "admin", "buyer-c", "grower-a"}) {
            call(actor, "GET", CART, null, FARM.equals(actor) ? 403 : 401);
        }
        String valid = listing("Roots","2","4");
        call(A, "POST", SELL, valid, 403);
        for (var body : List.of(listing(" ", "1", "1"), listing("X","-1","1"), listing("X","1","-1"),
                listing("X","1.001","1"), valid.replace("2025","2099"), valid.replace("vegetables","invalid"),
                valid.replace("demo/image","../image"), valid.replace("KG","TON"), "{}", "{")) {
            call(FARM, "POST", SELL, body, 400);
        }
        for (String params : List.of("size=51", "page=-1", "sort=NO", "minPrice=4&maxPrice=1")) {
            call(null, "GET", "/products?" + params, null, 400);
        }
        call(A, "POST", ORDERS, checkout(B), 404);
        call(A, "POST", ORDERS, checkout(A), 409);
    }

    @Test void inventoryAndUnits() throws Exception {
        long id = call(FARM, "POST", SELL, listing("Basil","4","8").replace("KG","BUNCH"), 201).get("id").asLong();
        call(A,"POST",CART + "/" + id,"{\"quantity\":0.5}",400);
        call(FARM, "PUT", SELL + "/" + id + "/stock","{\"availableQty\":-1,\"lowStockThreshold\":0}",400);
        stock(id, 1);
        assertTrue(get(FARM,"/me/inventory/low").toString().contains("Basil"));
        assertFalse(get(OTHER,"/me/inventory/low").toString().contains("Basil"));
        int empty = get(FARM,"/me/inventory").get("outOfStock").asInt();
        stock(id, 0);
        assertEquals(empty + 1, get(FARM,"/me/inventory").get("outOfStock").asInt());
        assertFalse(product(id).get("available").asBoolean());
        call(A,"POST",CART + "/" + id,"{\"quantity\":1}",409);
    }

    @Test void cartArithmeticAndIsolation() throws Exception {
        long id = create(FARM,"Test greens","20.01","4");
        String path = CART + "/" + id;
        amount("10.01", add(A,id,"0.5").get("total"));
        amount("30.02", add(A,id,"1").get("total"));
        amount("20.01", call(A,"PUT",path,"{\"quantity\":1}",200).get("total"));
        for (String qty : List.of("0","-1","1.0001","null")) {
            call(A,"PUT",path,"{\"quantity\":" + qty + "}",400);
        }
        call(A,"POST",path,"{\"quantity\":1,\"price\":0,\"customerId\":2}",400);
        call(A,"POST",path,"{\"quantity\":4}",409);
        amount("0", get(B,CART).get("total"));
        call(A,"DELETE",path,null,204);
        amount("0",get(A,CART).get("total"));
        add(A,id,"1");
        call(A,"DELETE",CART,null,204);
        assertEquals(0,get(A,CART).get("items").size());
    }

    @Test void wishlistIsUniqueAndPrivate() throws Exception {
        long id = create(FARM,"Saved beans","50","2");
        String path = WISH + "/" + id;
        int before = get(A,WISH).size();
        call(A,"PUT",path,null,204);
        call(A,"PUT",path,null,204);
        assertEquals(before + 1,get(A,WISH).size());
        assertFalse(get(B,WISH).toString().contains("Saved beans"));
        call(A,"DELETE",path,null,204);
        assertEquals(before,get(A,WISH).size());
    }

    @Test void purchaseSnapshotsAndReplay() throws Exception {
        long id = create(FARM,"Original beans","10","5");
        add(A,id,"2");
        call(FARM,"PUT",SELL + "/" + id,listing("Current beans","15.50",null),200);
        String body = checkout(A);
        var order = call(A,"POST",ORDERS,body,200);
        String orderId = order.get("id").asText();
        amount("31",order.get("total"));
        assertEquals(orderId,call(A,"POST",ORDERS,body,200).get("id").asText());
        amount("3",product(id).get("availableQty"));
        assertEquals(0,get(A,CART).get("items").size());
        call(B,"GET",ORDERS + "/" + orderId,null,404);
        call(B,"POST",ORDERS + "/" + orderId + "/cancel",null,404);
        call(FARM,"PUT",SELL + "/" + id,listing("Renamed beans","99",null),200);
        call(FARM,"DELETE",SELL + "/" + id,null,204);
        var history = get(A,ORDERS + "/" + orderId);
        amount("15.50",history.at("/items/0/price"));
        assertEquals("Current beans",history.at("/items/0/name").asText());
        assertTrue(history.hasNonNull("delivery"));
        assertTrue(get(A,ORDERS).toString().contains(orderId));
    }

    @Test void insufficientLastLinePreservesCartAndFirstStock() throws Exception {
        long a = create(FARM,"Early","2","8");
        long b = create(FARM,"Late","3","8");
        add(A,a,"3");
        add(A,b,"4");
        stock(b,2);
        call(A,"POST",ORDERS,checkout(A),409);
        assertEquals(2,get(A,CART).get("items").size());
        amount("8",product(a).get("availableQty"));
        amount("2",product(b).get("availableQty"));
    }

    @Test void failureDuringCartClearRollsBackFlushedWrites() throws Exception {
        long id = create(FARM,"Late failure","20","4");
        add(A,id,"2");
        int before = get(A,ORDERS).size();
        assertEquals(SCHEMA,db.queryForObject("select current_schema()",String.class));
        db.execute("""
            create function reject_clear() returns trigger language plpgsql as $$
            begin raise exception 'deliberate rollback test' using errcode='23514'; end $$;
            """);
        db.execute("create trigger reject_clear before delete on cart_items for each row execute function reject_clear()");
        try {
            call(A,"POST",ORDERS,checkout(A),409);
        } finally {
            db.execute("drop trigger reject_clear on cart_items");
            db.execute("drop function reject_clear()");
        }
        assertEquals(before,get(A,ORDERS).size());
        amount("4",product(id).get("availableQty"));
        assertEquals(1,get(A,CART).get("items").size());
        assertEquals(0,db.queryForObject("select count(*) from order_items where product_id=?",Integer.class,id));
    }

    @Test void simultaneousStockWithdrawalAndCheckoutSerialize() throws Exception {
        long id=create(FARM,"Withdrawn kilogram","25","1");
        add(A,id,"1");
        String input=checkout(A);
        int before=get(A,ORDERS+"/page").get("total").asInt();
        var gate=new CyclicBarrier(2);
        try(var threads=Executors.newVirtualThreadPerTaskExecutor()) {
            var buyer=threads.submit(()->{
                gate.await(10,TimeUnit.SECONDS);
                return request(A,"POST",ORDERS,input).statusCode();
            });
            var farmer=threads.submit(()->{
                gate.await(10,TimeUnit.SECONDS);
                stock(id,0);
                return true;
            });
            int status=buyer.get(30,TimeUnit.SECONDS);
            assertTrue(farmer.get(30,TimeUnit.SECONDS));
            assertTrue(status==200 || status==409);
            assertEquals(before+(status==200?1:0),get(A,ORDERS+"/page").get("total").asInt());
            assertEquals(status==200?0:1,get(A,CART).get("items").size());
            amount("0",product(id).get("availableQty"));
        }
    }

    @Test void concurrentBuyersCannotOversell() throws Exception {
        long id = create(FARM,"Last kilogram","25","1");
        add(A,id,"1");
        add(B,id,"1");
        var gate = new CyclicBarrier(2);
        try (var threads = Executors.newVirtualThreadPerTaskExecutor()) {
            var tasks = List.of(A,B).stream().map(buyer -> threads.submit(() -> {
                String body = checkout(buyer);
                gate.await(10,TimeUnit.SECONDS);
                return request(buyer,"POST",ORDERS,body).statusCode();
            })).toList();
            var results = new java.util.ArrayList<Integer>();
            for (var task : tasks) results.add(task.get(30,TimeUnit.SECONDS));
            assertEquals(List.of(200,409),results.stream().sorted().toList());
        }
        amount("0",product(id).get("availableQty"));
        assertEquals(1,get(A,CART).get("items").size() + get(B,CART).get("items").size());
        assertEquals(1,db.queryForObject("select count(*) from order_items where product_id=?",Integer.class,id));
    }

    @Test void multiFarmerStatusRevenueAndCancellation() throws Exception {
        long a = create(FARM,"Seller A crop","22","8");
        long b = create(OTHER,"Seller B crop","8","10");
        var before = get(FARM,"/me/sales").get("revenue").decimalValue();
        add(A,a,"2");
        amount("68",add(A,b,"3").get("total"));
        String id = call(A,"POST",ORDERS,checkout(A),200).get("id").asText();
        var portion = get(FARM,RECEIVED).get(0);
        assertEquals(id,portion.get("id").asText());
        assertEquals(1,portion.get("items").size());
        assertFalse(portion.hasNonNull("delivery"));
        assertFalse(portion.toString().contains("Seller B crop"));
        amount("44",portion.get("total"));
        amount("24",get(OTHER,RECEIVED).at("/0/total"));
        status("grower-c",id,"CONFIRMED",404);
        status(FARM,id,"SHIPPED",409);
        status(FARM,id,"CONFIRMED",200);
        assertEquals("PENDING",get(OTHER,RECEIVED).at("/0/status").asText());
        status(OTHER,id,"CANCELLED",200);
        status(OTHER,id,"CANCELLED",409);
        amount("10",product(b).get("availableQty"));
        amount("6",product(a).get("availableQty"));
        amount("44",get(A,ORDERS + "/" + id).get("activeTotal"));
        status(FARM,id,"PREPARING",200);
        status(FARM,id,"SHIPPED",200);
        call(A,"POST",ORDERS + "/" + id + "/cancel",null,409);
        amount(before.toString(),get(FARM,"/me/sales").get("revenue"));
        status(FARM,id,"DELIVERED",200);
        status(FARM,id,"CANCELLED",409);
        assertEquals("DELIVERED",get(A,ORDERS + "/" + id).get("status").asText());
        amount(before.add(new java.math.BigDecimal("44")).toString(),get(FARM,"/me/sales").get("revenue"));
    }

    @Test void buyerCancellationRestoresOnlyActiveLines() throws Exception {
        long a = create(FARM,"Partial A","2","10");
        long b = create(OTHER,"Partial B","2","10");
        add(B,a,"2");
        add(B,b,"3");
        String id = call(B,"POST",ORDERS,checkout(B),200).get("id").asText();
        status(FARM,id,"CANCELLED",200);
        String path = ORDERS + "/" + id + "/cancel";
        assertEquals("CANCELLED",call(B,"POST",path,null,200).get("status").asText());
        call(B,"POST",path,null,409);
        amount("10",product(a).get("availableQty"));
        amount("10",product(b).get("availableQty"));
    }

    @Test void competingCancellationsOnlyRestoreOnce() throws Exception {
        long productId = create(FARM,"Last basket","24","6");
        add(B,productId,"4");
        String id = call(B,"POST",ORDERS,checkout(B),200).get("id").asText();
        var gate = new CyclicBarrier(2);
        try (var threads = Executors.newVirtualThreadPerTaskExecutor()) {
            var customer = threads.submit(() -> {
                gate.await(10,TimeUnit.SECONDS);
                return request(B,"POST",ORDERS + "/" + id + "/cancel",null).statusCode();
            });
            var seller = threads.submit(() -> {
                gate.await(10,TimeUnit.SECONDS);
                return request(FARM,"PUT",RECEIVED + "/" + id + "/status","{\"status\":\"CANCELLED\"}").statusCode();
            });
            var codes = List.of(customer.get(30,TimeUnit.SECONDS),seller.get(30,TimeUnit.SECONDS));
            assertEquals(List.of(200,409),codes.stream().sorted().toList());
        }
        amount("6",product(productId).get("availableQty"));
    }

}
