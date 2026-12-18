package org.acme.market;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.ext.Provider;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.jboss.logging.Logger;

@Provider
public class CallCounterFilter implements ContainerRequestFilter {

    static final AtomicInteger CALLS = new AtomicInteger();
    private static final Logger LOG = Logger.getLogger(CallCounterFilter.class);

    @Override
    public void filter(ContainerRequestContext ctx) {
        String path = ctx.getUriInfo().getPath();
        if (path.contains("api/prices")) {
            LOG.infof("call #%d  %s", CALLS.incrementAndGet(), path);
        }
    }

    @Path("/api/stats")
    @Produces(MediaType.APPLICATION_JSON)
    public static class Stats {

        @GET
        public Map<String, Integer> stats() {
            return Map.of("calls", CALLS.get());
        }

        @POST
        @Path("/reset")
        public Map<String, Integer> reset() {
            CALLS.set(0);
            return Map.of("calls", 0);
        }
    }
}