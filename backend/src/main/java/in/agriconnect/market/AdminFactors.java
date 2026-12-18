package in.agriconnect.market;

import in.agriconnect.security.RuntimeMode;
import java.nio.ByteBuffer;
import java.security.*;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.*;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static in.agriconnect.market.MarketException.*;

/** Console enrollment only. The encryption key lives outside the database. */
@Service
public class AdminFactors {
    private final JdbcClient db;
    private final SecretKeySpec key;
    private final boolean mandatory;

    AdminFactors(JdbcClient db, RuntimeMode mode, Environment env) {
        this.db=db;
        mandatory=!mode.development();
        String configured=env.getProperty("MFA_KEY","");
        if (configured.isEmpty() && !mandatory) {
            // Dev key is separate from uploads and never served by the API.
            var path=java.nio.file.Path.of(env.getProperty("MAIL_DIR","../.local/mail")).resolveSibling("mfa.key");
            try {
                java.nio.file.Files.createDirectories(path.getParent());
                if (!java.nio.file.Files.exists(path))
                    java.nio.file.Files.writeString(path,Base64.getEncoder().encodeToString(AccountLinks.random(32)),
                            java.nio.file.StandardOpenOption.CREATE_NEW);
                configured=java.nio.file.Files.readString(path);
            } catch (java.io.IOException e) { throw new IllegalStateException("Cannot initialize local MFA key"); }
        }
        byte[] raw=Base64.getDecoder().decode(configured);
        if(raw.length!=32) throw new IllegalStateException("Configure a 256-bit MFA key");
        key=new SecretKeySpec(raw,"AES");
    }

    private byte[] crypt(long id, byte[] bytes, boolean encrypt) {
        try {
            byte[] nonce=encrypt ? AccountLinks.random(12) : Arrays.copyOf(bytes,12);
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(encrypt ? Cipher.ENCRYPT_MODE : Cipher.DECRYPT_MODE,key,new GCMParameterSpec(128,nonce));
            cipher.updateAAD(ByteBuffer.allocate(8).putLong(id).array());
            if (!encrypt) return cipher.doFinal(bytes,12,bytes.length-12);
            var ciphertext=cipher.doFinal(bytes);
            return ByteBuffer.allocate(12+ciphertext.length).put(nonce).put(ciphertext).array();
        } catch (GeneralSecurityException e) { throw new IllegalStateException("Cannot access authenticator"); }
    }

    static String base32(byte[] seed) {
        var result=new StringBuilder();
        int buffer=0,bits=0;
        for (byte b:seed) {
            buffer=(buffer<<8)|(b&255);
            bits+=8;
            while(bits>=5) {
                bits-=5;
                result.append("ABCDEFGHIJKLMNOPQRSTUVWXYZ234567".charAt((buffer>>bits)&31));
            }
        }
        if(bits!=0) throw new IllegalArgumentException("Use a 20-byte key");
        return result.toString();
    }

    public static String code(byte[] seed, long step) {
        try {
            var mac=Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(seed,"HmacSHA1"));
            var hash=mac.doFinal(ByteBuffer.allocate(8).putLong(step).array());
            int value=ByteBuffer.wrap(hash).getInt(hash[hash.length-1]&15)&0x7fffffff;
            return String.format(Locale.ROOT,"%06d",value%1000000);
        } catch (GeneralSecurityException impossible) { throw new IllegalStateException(); }
    }

    static long match(byte[] seed, String input, long previous) {
        long now=System.currentTimeMillis()/30000;
        for(long step=now+1;step>=now-1 && step>previous;step--)
            if(MessageDigest.isEqual(AccountLinks.digest(code(seed,step)),AccountLinks.digest(input))) return step;
        throw unauthorized();
    }

    @Transactional
    public List<String> enroll(long id, byte[] seed, String proof) {
        long step=match(seed,proof,-1);
        if(db.sql("update users set auth_version=auth_version+1 where id=? and role='ADMIN' and enabled")
                .param(id).update()!=1) throw forbidden();
        db.sql("insert into admin_factors(user_id,encrypted_seed,last_step) values(?,?,?)")
                .params(id,crypt(id,seed,true),step).update();
        List<String> codes=new ArrayList<>();
        for(int i=0;i<8;i++) {
            String code=HexFormat.of().formatHex(AccountLinks.random(16));
            db.sql("insert into recovery_codes(user_id,digest) values(?,?)")
                    .params(id,AccountLinks.digest(code)).update();
            codes.add(code);
        }
        return codes;
    }

    @Transactional
    public void check(long id, String input) {
        var row=db.sql("select encrypted_seed,last_step from admin_factors where user_id=? for update")
                .param(id).query((rs,n)->new Factor(rs.getBytes(1),rs.getLong(2))).optional();
        if(row.isEmpty()) {
            if(mandatory) throw unauthorized();
            return;
        }
        if(input==null || input.isBlank()) throw conflict("Enter your authenticator or recovery code.");
        if(input.matches("[0-9]{6}")) {
            long step=match(crypt(id,row.get().seed(),false),input,row.get().step());
            db.sql("update admin_factors set last_step=? where user_id=?").params(step,id).update();
        } else if(db.sql("delete from recovery_codes where user_id=? and digest=?")
                .params(id,AccountLinks.digest(input)).update()!=1) throw unauthorized();
    }
    private record Factor(byte[] seed,long step) {}
}
