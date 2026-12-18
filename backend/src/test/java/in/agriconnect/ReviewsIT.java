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

    @Test void scopedPagesIncludeDeliveryAndExcludeOtherSellers() throws Exception {
        long id=create(FARM,"Unique melon","21","19");
        for(int n=0;n<11;n++) {
            add(A,id,"1");
            call(A,"POST",ORDERS,checkout(A),200);
        }
        deliver(A,id);
        assertEquals(10,get(A,ORDERS+"/page").get("items").size());
        assertTrue(get(A,ORDERS+"/page?page=1").get("items").size()>=2);
        assertEquals(12,get(FARM,RECEIVED+"/page?q=melon").get("total").asInt());
        var line=get(FARM,RECEIVED+"/page?q=melon&status=DELIVERED").get("items").get(0);
        assertTrue(line.get("items").get(0).hasNonNull("deliveredAt"));
        assertTrue(line.get("delivery").isNull());
        assertEquals(0,get(OTHER,RECEIVED+"/page?q=melon").get("total").asInt());
        assertTrue(get(FARM,RECEIVED+"/analytics").get("buckets").size()>0);
        call(B,"GET",RECEIVED+"/analytics",null,403);
        call(A,"GET",ORDERS+"/page?page=-1",null,400);
        call(OTHER,"GET",RECEIVED+"/page?from=x",null,400);
    }

    @Test void wishlistPagesAndDirectorySelections() throws Exception {
        for(var item:get(null,"/products?size=13").get("items"))
            call(A,"PUT",WISH+"/"+item.get("id").asLong(),null,204);
        assertEquals(12,get(A,WISH+"/page").get("items").size());
        assertEquals(1,get(A,WISH+"/page?page=1").get("items").size());
        assertEquals(13,get(A,WISH+"/ids").size());
        assertEquals(0,get(B,WISH+"/ids").size());
        String slug=get(null,"/farm-options").get(0).get("slug").asString();
        assertEquals(1,get(null,"/farmers?slugs="+slug).get("items").size());
        assertTrue(get(null,"/farmers?page=1").get("items").isEmpty());
    }

    @org.springframework.beans.factory.annotation.Autowired org.springframework.web.context.WebApplicationContext context;

    @Test void quotaCountsPendingBytesAndOnlyTheOwner() throws Exception {
        long owner=db.queryForObject("select id from users where email='grower-b@demo.invalid'",Long.class);
        long version=db.queryForObject("select auth_version from users where id=?",Long.class,owner);
        String key="uploads/"+java.util.UUID.randomUUID();
        db.update("insert into uploaded_images(storage_key,farmer_id,size_bytes,pending) values(?,?,104857600,true)",key,owner);
        var mvc=org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(context)
                .apply(org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity()).build();
        var bytes=new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(16,16,1),"png",bytes);
        var photo=new org.springframework.mock.web.MockMultipartFile("file","test.png","image/png",bytes.toByteArray());
        var auth=new in.agriconnect.security.Identity(owner,"FARMER",version).authenticated();
        var result=mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart("/api/v1/me/images")
                .file(photo).with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication(auth)))
                .andReturn().getResponse();
        assertEquals(409,result.getStatus());
        assertTrue(result.getContentAsString().contains("quota"));
    }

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
