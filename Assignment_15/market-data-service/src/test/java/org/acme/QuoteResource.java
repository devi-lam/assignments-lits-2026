package org.acme;

import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.jboss.logging.Logger;

@Path("/quotes")
@Produces(MediaType.APPLICATION_JSON)
public class QuoteResource {

    private static final Logger LOG = Logger.getLogger(QuoteResource.class);
    private static final AtomicInteger CALLS = new AtomicInteger();
    private static final Map<String, Double> PRICES =
            Map.of("AAPL", 231.40, "MSFT", 425.10, "GOOG", 178.25, "TSLA", 352.80);

    public static class Quote {
        public String symbol;
        public double price;
        public String currency = "USD";
        public Quote() {}
        public Quote(String symbol, double price) { this.symbol = symbol; this.price = price; }
    }

    private static Quote priceOf(String s) {
        String sym = s.trim().toUpperCase();
        return new Quote(sym, PRICES.getOrDefault(sym, 100.0));
    }

    @GET
    @Path("/{symbol}")                       // dipakai resolver per-item
    public Quote one(@PathParam("symbol") String symbol) {
        LOG.infof("call #%d  GET /quotes/%s", CALLS.incrementAndGet(), symbol);
        return priceOf(symbol);
    }

    @GET                                     // dipakai batch resolver
    public List<Quote> many(@QueryParam("symbols") String symbols) {
        LOG.infof("call #%d  GET /quotes?symbols=%s", CALLS.incrementAndGet(), symbols);
        if (symbols == null || symbols.isBlank()) return List.of();
        return Arrays.stream(symbols.split(",")).map(QuoteResource::priceOf).toList();
    }

    @GET
    @Path("/stats")
    public Map<String, Integer> stats() { return Map.of("calls", CALLS.get()); }

    @POST
    @Path("/stats/reset")
    public Map<String, Integer> reset() { CALLS.set(0); return Map.of("calls", 0); }
}