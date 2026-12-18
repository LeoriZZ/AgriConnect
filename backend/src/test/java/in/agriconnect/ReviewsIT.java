package in.agriconnect;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import static org.junit.jupiter.api.Assertions.*;

@ActiveProfiles("dev")
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,properties="DEMO_MODE=true")
class ReviewsIT extends ApiFixture {
    private static final String STARS = """
        {"rating":5,"message":"Excellent condition"}
        """;

    private void deliver(String buyer, long id) throws Exception {
        add(buyer,id,"1");
        String order=call(buyer,"POST",ORDERS,checkout(buyer),200).get("id").asString();
        for(var stage : new String[]{"CONFIRMED","PREPARING","SHIPPED","DELIVERED"}) {
            status(FARM,order,stage,200);
        }
    }

    @Test void eligibilityOwnershipAndRatingArithmetic() throws Exception {
        long id=create(FARM,"Red peppers","79","15");
        String reviews="/me/reviews/"+id;
        call(A,"POST",reviews,STARS,403);
        call(FARM,"POST",reviews,STARS,403);
        deliver(A,id);
        call(A,"POST",reviews,STARS.replace("5","6"),400);
        call(A,"POST",reviews,STARS,204);
        call(A,"POST",reviews,STARS,409);
        call(B,"PUT",reviews,STARS,403);
        call(B,"DELETE",reviews,null,404);
        deliver(B,id);
        call(B,"POST",reviews,STARS.replace("5","2"),204);
        amount("3.5",product(id).get("averageRating"));
        assertEquals(2,product(id).get("reviewCount").asInt());
        call(B,"PUT",reviews,STARS.replace("5","4"),204);
        amount("4.5",product(id).get("averageRating"));
        call(B,"DELETE",reviews,null,204);
        amount("5",product(id).get("averageRating"));
        call(A,"DELETE",reviews,null,204);
        assertTrue(product(id).get("averageRating").isNull());
    }

    @Test void directoryIncludesOnlyPublicSamplesAndThresholdIsPrivate() throws Exception {
        long id=create(FARM,"Kitchen harvest","79","15");
        assertTrue(product(id).get("lowStockThreshold").isNull());
        assertEquals(6,get(null,"/farmers").get("total").asInt());
        assertEquals(400,request(null,"GET","/farmers?page=-1",null).statusCode());
        call(A,"GET","/admin/reviews",null,403);
        call(A,"GET","/admin/products",null,403);
        call(A,"GET","/products/"+id+"/reviews?page=-1",null,400);
    }

    @Test void detachedCleanupProtectsRecentForeignPendingAndReferencedPhotos() throws Exception {
        String path="/me/images/detached";
        long owner=db.queryForObject("select id from users where email='grower-a@demo.invalid'",Long.class);
        String attached="uploads/"+java.util.UUID.randomUUID(), recent="uploads/"+java.util.UUID.randomUUID(),
               orphan="uploads/"+java.util.UUID.randomUUID();
        for (String key : new String[]{attached,recent,orphan}) {
            db.update("insert into uploaded_images(storage_key,farmer_id) values(?,?)",key,owner);
        }
        String input=listing("Garden","20","1").replace("demo/image.png",attached);
        long product=call(FARM,"POST",SELL,input,201).get("id").asLong();
        call(FARM,"DELETE",SELL+"/"+product,null,204);
        db.update("update uploaded_images set created_at=now()-interval '2 days' where storage_key in (?,?)",attached,orphan);
        db.update("update uploaded_images set pending=true where storage_key=?",orphan);
        call(FARM,"POST",SELL,input.replace(attached,orphan),403);
        call(A,"DELETE",path,null,403);
        assertEquals(0,call(OTHER,"DELETE",path+"?preview=false",null,200).get("removed").asInt());
        assertEquals(1,call(FARM,"DELETE",path,null,200).get("eligible").asInt());
        assertEquals(1,call(FARM,"DELETE",path+"?preview=false",null,200).get("removed").asInt());
        assertEquals(0,call(FARM,"DELETE",path+"?preview=false",null,200).get("removed").asInt());
        assertEquals(2,db.queryForObject("select count(*) from uploaded_images where storage_key in (?,?)",Integer.class,attached,recent));
    }

    @Test void onlyOwnUploadsMayBeAttached() throws Exception {
        long owner=db.queryForObject("select id from users where email='grower-a@demo.invalid'",Long.class);
        String key="uploads/"+java.util.UUID.randomUUID();
        db.update("insert into uploaded_images(storage_key,farmer_id) values(?,?)",key,owner);
        String input=listing("Fruit","20","1").replace("demo/image.png",key);
        call(OTHER,"POST",SELL,input,403);
        call(FARM,"POST",SELL,input,201);
        call(FARM,"POST",SELL,input.replace(key,"../bad.jpg"),400);
    }
}
