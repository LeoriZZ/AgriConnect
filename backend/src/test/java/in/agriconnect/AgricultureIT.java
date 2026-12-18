package in.agriconnect;

import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import static org.junit.jupiter.api.Assertions.*;

@ActiveProfiles("dev")
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,properties="DEMO_MODE=true")
class AgricultureIT extends ApiFixture {
    @Test void boundedHighlightsAndCompactInboxMatchFullResponses() throws Exception {
        var full=get(null,"/harvest?month=1");
        var small=get(null,"/harvest?month=1&size=1");
        assertEquals(1,small.size());
        assertEquals(full.get(0),small.get(0));
        call(null,"GET","/harvest?month=1&size=13",null,400);
        var feed=get(A,"/me/notifications");
        var counts=get(A,"/me/notifications?countsOnly=true");
        assertEquals(feed.get("unread"),counts.get("unread"));
        assertEquals(feed.get("total"),counts.get("total"));
        assertEquals(0,counts.get("items").size());
    }

    static final String BULK="/me/bulk", PROMO="/me/promotions", FEED="/me/notifications";
    final LocalDate date=LocalDate.now(ZoneId.of("Asia/Kolkata"));

    @BeforeEach void clearCarts() throws Exception {
        for(String user:List.of(A,B)) call(user,"DELETE",CART,null,204);
    }

    @Test void onlySharedRoundedCoordinatesReachDirectory() throws Exception {
        String data="""
            {"farmName":"River Orchard","description":"Local produce","city":"Hassan","district":"Hassan",
            "state":"Karnataka","location":"Private address","specialties":"Fruit","contactPreference":"NONE",
            "publicName":"Public grower","latitude":12.8345,"longitude":76.678}
            """;
        call("grower-e","PUT","/me/farm",data.replace("12.8345","91"),400);
        var farm=call("grower-e","PUT","/me/farm",data,200);
        amount("12.8",farm.get("latitude"));
        amount("76.7",farm.get("longitude"));
        long id=farm.get("userId").asLong();
        db.update("update farmer_profiles set verified=true,verification_status='APPROVED' where user_id=?",id);
        var shown=get(null,"/farmers/"+farm.get("slug").asString());
        assertFalse(shown.has("location"));
        amount("12.8",shown.get("latitude"));
        assertEquals("Public grower",shown.get("publicName").asString());
    }

    @Test void harvestAndComparison() throws Exception {
        assertTrue(get(null,"/harvest?month=9&family=Grains").size()>0);
        assertEquals(0,get(null,"/harvest?month=3&crop=mango").size());
        assertFalse(get(null,"/harvest?month=5&crop=mango").get(0).get("available").asBoolean());
        call(null,"GET","/harvest?month=0",null,400);
        call(FARM,"PUT","/admin/seasons/rice","{}",403);
        long id=get(null,"/products?q=Yelakki").get("items").get(0).get("id").asLong();
        var offers=get(null,"/compare/"+id+"?grams=500");
        assertEquals(2,offers.size());
        amount("37.50",offers.get(0).get("perUnit"));
        for(var row:offers) assertEquals("Yelakki",row.get("listing").get("variety").asString());
        call(null,"GET","/compare/"+id+"?grams=200",null,400);
    }

    @Test void favouritesArePrivateAndUnique() throws Exception {
        var path="/me/favourites";
        var save=path+"/kolar-valley-farm";
        call(FARM,"PUT",save,null,403);
        call(A,"PUT",save,null,204);
        call(A,"PUT",save,null,204);
        assertEquals(1,get(A,path).size());
        assertEquals(0,get(B,path).size());
        call(A,"DELETE",save,null,204);
        assertEquals(0,get(A,path).size());
    }

    String inquiry() throws Exception {
        long id=create(FARM,"Bulk test","20","30");
        String body="""
          {"productId":%d,"needed":"%s","quantity":50,"requestKey":"%s"}
          """.formatted(id,date.plusDays(5),UUID.randomUUID());
        long unread=get(FARM,FEED).get("unread").asLong();
        call(A,"POST",BULK,body,204);
        call(A,"POST",BULK,body,204);
        assertEquals(unread+1,get(FARM,FEED).get("unread").asLong());
        amount("30",product(id).get("availableQty"));
        return BULK+"/"+get(A,BULK).get(0).get("id").asLong();
    }
    String terms() {
        return """
          {"offered":20,"price":15,"availableOn":"%s","validUntil":"%s"}
          """.formatted(date.plusDays(3),date.plusDays(2));
    }

    @Test void quoteDecisionsAndPrivacy() throws Exception {
        var path=inquiry();
        call(OTHER,"PUT",path+"/quote",terms(),404);
        call(A,"PUT",path+"/decision/ACCEPT",null,409);
        call(FARM,"PUT",path+"/quote",terms(),204);
        call(FARM,"PUT",path+"/quote",terms(),409);
        call(B,"PUT",path+"/decision/ACCEPT",null,404);
        call(A,"PUT",path+"/decision/ACCEPT",null,204);
        call(FARM,"PUT",path+"/decision/WITHDRAW",null,409);
        assertEquals("ACCEPTED",get(A,BULK).get(0).get("status").asString());
        var id=get(A,BULK).get(0).get("productId").asLong();
        amount("30",product(id).get("availableQty"));
    }

    @Test void expiredWithdrawnAndCancelled() throws Exception {
        String path=inquiry();
        call(A,"PUT",path+"/decision/CANCEL",null,204);
        call(FARM,"PUT",path+"/quote",terms(),409);
        path=inquiry();
        call(FARM,"PUT",path+"/quote",terms(),204);
        call(FARM,"PUT",path+"/decision/WITHDRAW",null,204);
        call(A,"PUT",path+"/decision/ACCEPT",null,409);
        path=inquiry();
        call(FARM,"PUT",path+"/quote",terms(),204);
        db.update("update quotations set valid_until=? where request_id=?",date.minusDays(1),Long.parseLong(path.substring(path.lastIndexOf('/')+1)));
        assertEquals("EXPIRED",get(A,BULK).get(0).get("status").asString());
        call(A,"PUT",path+"/decision/ACCEPT",null,409);
    }

    @Test void notificationOwnership() throws Exception {
        inquiry();
        String read=FEED+"/"+get(FARM,FEED).get("items").get(0).get("id").asLong();
        call(OTHER,"PUT",read,null,404);
        call(FARM,"PUT",read,null,204);
        assertTrue(get(FARM,FEED).get("items").get(0).get("seen").asBoolean());
        call(FARM,"PUT",FEED,null,204);
        assertEquals(0,get(FARM,FEED).get("unread").asLong());
    }

    String campaign(String code) {
        return """
          {"code":"%s","kind":"PERCENT","amount":25,"minimum":20,"cap":12,"starts":"%s","ends":"%s","quota":1}
          """.formatted(code,date.minusDays(2),date.plusDays(2));
    }
    String purchase(String user,String code) throws Exception {
        return checkout(user).replace("}",",\"coupon\":\""+code+"\"}");
    }

    @Test void scopedDiscountAndPriceHistory() throws Exception {
        call(A,"POST",PROMO,campaign("SCOPE"),403);
        call(FARM,"POST",PROMO,campaign("SCOPE"),204);
        call(OTHER,"PUT",PROMO+"/SCOPE?active=false",null,404);
        add(A,create(OTHER,"Excluded","50","4"),"1");
        call(A,"POST",ORDERS,purchase(A,"SCOPE"),409);
        add(A,create(FARM,"Included","60","4"),"1");
        var preview=call(A,"POST","/me/discount","{\"code\":\"SCOPE\"}",200);
        amount("12",preview.get("discount"));
        var key=purchase(A,"SCOPE");
        var result=call(A,"POST",ORDERS,key,200);
        amount("98",result.get("total"));
        assertEquals(result.get("id"),call(A,"POST",ORDERS,key,200).get("id"));
        call(FARM,"PUT",PROMO+"/SCOPE?active=false",null,204);
        amount("12",get(A,ORDERS+"/"+result.get("id").asString()).get("discount"));
    }

    @Test void expiredAndInactive() throws Exception {
        add(A,create(FARM,"Summer","50","4"),"1");
        call(FARM,"POST",PROMO,campaign("PAST").replace(date.plusDays(2).toString(),date.minusDays(1).toString()),204);
        call(A,"POST",ORDERS,purchase(A,"PAST"),409);
        call(FARM,"POST",PROMO,campaign("PAUSED"),204);
        call(FARM,"PUT",PROMO+"/PAUSED?active=false",null,204);
        call(A,"POST",ORDERS,purchase(A,"PAUSED"),409);
    }

    @Test void simultaneousLastRedemption() throws Exception {
        call(FARM,"POST",PROMO,campaign("ONE"),204);
        long id=create(FARM,"Last coupon","50","10");
        for(var user:List.of(A,B)) add(user,id,"1");
        var gate=new CyclicBarrier(2);
        try(var pool=Executors.newFixedThreadPool(2)) {
            var results=new ArrayList<Future<Integer>>();
            for(var user:List.of(A,B)) {
                var data=purchase(user,"ONE");
                results.add(pool.submit(()->{gate.await();return request(user,"POST",ORDERS,data).statusCode();}));
            }
            assertEquals(Set.of(200,409),Set.of(results.get(0).get(),results.get(1).get()));
        }
        amount("9",product(id).get("availableQty"));
        assertEquals(1,db.queryForObject("select count(*) from orders where coupon='ONE'",Integer.class));
    }

    @Test void rollbackRestoresCouponAndInbox() throws Exception {
        call(FARM,"POST",PROMO,campaign("ROLLBACK").replace("PERCENT","FIXED").replace("12,","100,"),204);
        long id=create(FARM,"Rollback","20","3");
        add(A,id,"1");
        var data=purchase(A,"ROLLBACK");
        var before=get(A,FEED).get("total");
        db.execute("create function late_error() returns trigger language plpgsql as $$ begin raise exception 'test' using errcode='23514'; end $$");
        db.execute("create trigger late_error before delete on cart_items for each row execute function late_error()");
        try { call(A,"POST",ORDERS,data,409); }
        finally { db.execute("drop trigger late_error on cart_items"); db.execute("drop function late_error()"); }
        assertEquals(before,get(A,FEED).get("total"));
        amount("3",product(id).get("availableQty"));
        amount("0",call(A,"POST",ORDERS,data,200).get("total"));
    }
}
