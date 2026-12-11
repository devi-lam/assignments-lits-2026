package org.acme.rest;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.acme.entity.Holding;
import org.acme.market.MarketDataClient;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.resteasy.reactive.RestPath;

import java.math.BigDecimal;
import java.util.List;

@Path("/api/portfolios")
@Produces(MediaType.APPLICATION_JSON)
public class PortfolioResource {

    public record Valuation(String portfolio, BigDecimal totalValue, BigDecimal totalCost) {}

    @Inject
    @RestClient
    MarketDataClient marketData;

    @GET
    @Path("/{name}/valuation")
    public Valuation valuation(@RestPath String name) {
        List<Holding> holdings = Holding.findByPortfolio(name);

        BigDecimal value = BigDecimal.ZERO;
        BigDecimal cost = BigDecimal.ZERO;

        for (Holding h : holdings) {
            BigDecimal price = marketData.quote(h.symbol).price();
            value = value.add(price.multiply(BigDecimal.valueOf(h.quantity)));
            cost = cost.add(h.costBasis());
        }
        return new Valuation(name, value, cost);
    }
}