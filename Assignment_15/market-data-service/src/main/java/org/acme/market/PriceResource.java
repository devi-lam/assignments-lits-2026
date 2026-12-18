package org.acme.market;

import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import org.jboss.resteasy.reactive.RestPath;

import java.util.Arrays;
import java.util.List;

import java.math.BigDecimal;

@Path("/api/prices")
@Produces(MediaType.APPLICATION_JSON)
public class PriceResource {

    public record Quote(String symbol, BigDecimal price) {}

    @Inject
    PriceBook priceBook;

    @GET
    @Path("/{symbol}")
    public Quote quote(@RestPath String symbol) {
        BigDecimal price = priceBook.priceOf(symbol)
                .orElseThrow(() -> new NotFoundException("Unknown symbol " + symbol));
        return new Quote(symbol.toUpperCase(), price);
    }

    @GET
    public List<Quote> quotes(@QueryParam("symbols") String symbols) {
        if (symbols == null || symbols.isBlank()) {
            return List.of();
        }
        return Arrays.stream(symbols.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .flatMap(s -> priceBook.priceOf(s)
                        .map(p -> new Quote(s.toUpperCase(), p))
                        .stream())
                .toList();
    }
}

