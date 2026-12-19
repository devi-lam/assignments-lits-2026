package org.acme.rest;

import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.net.URI;
import java.util.List;
import java.util.Map;
import org.acme.entity.Holding;
import org.acme.trading.Portfolio;

@Path("/api/holdings")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class HoldingResource {

    @GET
    public List<Holding> list(@QueryParam("portfolio") String portfolioName) {
        if (portfolioName == null || portfolioName.isBlank()) {
            return Holding.listAll();
        }
        return Holding.findByPortfolio(portfolioName);
    }

    @GET
    @Path("/{id}")
    public Response get(@PathParam("id") Long id) {
        Holding holding = Holding.findById(id);
        if (holding == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(Map.of("error", "NOT_FOUND"))
                    .build();
        }
        return Response.ok(holding).build();
    }

    @POST
    @Transactional
    public Response create(Holding input) {
        if (input.quantity <= 0 || input.symbol == null || input.symbol.isBlank()
                || input.portfolioName == null || input.portfolioName.isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of("error", "INVALID_HOLDING"))
                    .build();
        }
        Portfolio portfolio = Portfolio.find("name", input.portfolioName).firstResult();
        if (portfolio == null) {
            return Response.status(Response.Status.NOT_FOUND)
                    .entity(Map.of("error", "PORTFOLIO_NOT_FOUND"))
                    .build();
        }
        Holding holding = new Holding();
        holding.portfolio = portfolio;
        holding.portfolioName = input.portfolioName;
        holding.symbol = input.symbol.trim().toUpperCase();
        holding.quantity = input.quantity;
        holding.averagePrice = input.averagePrice != null ? input.averagePrice : input.purchasePrice;
        holding.purchasePrice = holding.averagePrice;
        holding.persist();
        return Response.created(URI.create("/api/holdings/" + holding.id))
                .entity(holding)
                .build();
    }
}
