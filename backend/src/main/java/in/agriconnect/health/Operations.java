package in.agriconnect.health;

import com.zaxxer.hikari.HikariDataSource;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.nio.file.*;
import java.util.UUID;
import java.util.concurrent.atomic.LongAdder;
import org.slf4j.*;
import org.springframework.core.env.Environment;
import org.springframework.core.annotation.Order;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.filter.OncePerRequestFilter;

@RestController
@Order(org.springframework.core.Ordered.HIGHEST_PRECEDENCE)
public class Operations extends OncePerRequestFilter {
    private static final Logger audit = LoggerFactory.getLogger(Operations.class);
    private final LongAdder limited=new LongAdder(), failures=new LongAdder(), requests=new LongAdder();
    private final HikariDataSource pool;
    private final Path disk;

    public Operations(HikariDataSource pool, Environment env) {
        this.pool=pool;
        disk=Path.of(env.getProperty("IMAGE_DIR","../.local/uploads")).toAbsolutePath();
    }

    @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain)
            throws ServletException,IOException {
        String id=UUID.randomUUID().toString();
        response.setHeader("X-Request-ID",id);
        long start=System.nanoTime();
        try(var ignored=MDC.putCloseable("requestId",id)) {
            boolean completed=false;
            try {
                chain.doFilter(request,response);
                completed=true;
            } finally {
                requests.increment();
                int status=completed ? response.getStatus() : 500;
                if(status==429) limited.increment();
                if(status>=500) failures.increment();
                if(status==429 || status>=500 || System.nanoTime()-start>2_000_000_000L)
                    audit.warn("Request status={} durationMs={}",status,(System.nanoTime()-start)/1_000_000);
            }
        }
    }

    public record Snapshot(long requests,long errors,long throttled,int active,int waiting,int maximum,long usableBytes) {}

    @GetMapping("/api/v1/admin/operations")
    public Snapshot snapshot() throws IOException {
        var stats=pool.getHikariPoolMXBean();
        Path location=disk;
        while(location!=null && !Files.exists(location)) location=location.getParent();
        return new Snapshot(requests.sum(),failures.sum(),limited.sum(),stats.getActiveConnections(),
            stats.getThreadsAwaitingConnection(),pool.getMaximumPoolSize(),
            location==null ? -1 : Files.getFileStore(location).getUsableSpace());
    }
}
