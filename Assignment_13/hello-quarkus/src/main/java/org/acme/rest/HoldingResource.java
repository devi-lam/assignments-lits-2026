package org.acme.rest;

import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.acme.entity.Holding;
import org.jboss.resteasy.reactive.RestPath;
import org.jboss.resteasy.reactive.RestQuery;

import java.net.URI;
import java.util.List;

@Path("/api/holdings")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class HoldingResource {

    // GET /api/holdings or /api/holdings?portfolio=growth
    @GET
    public List<Holding> list(@RestQuery String portfolio) {
        if (portfolio == null || portfolio.isBlank()) {
            return Holding.listAll();
        }
        return Holding.findByPortfolio(portfolio);
    }

    // GET /api/holdings/42
    @GET
    @Path("/{id}")
    public Holding get(@RestPath Long id) {
        Holding holding = Holding.findById(id);
        if (holding == null) {
            throw new NotFoundException("Holding " + id + " not found");
        }
        return holding;
    }

    // POST /api/holdings
    @POST
    @Transactional
    public Response create(@Valid Holding holding) {
        holding.id = null;          // never trust a client-supplied id
        holding.persist();
        return Response.created(URI.create("/api/holdings/" + holding.id))
                .entity(holding)
                .build();
    }

    // PUT /api/holdings/42
    @PUT
    @Path("/{id}")
    @Transactional
    public Holding update(@RestPath Long id, @Valid Holding input) {
        Holding existing = Holding.findById(id);
        if (existing == null) {
            throw new NotFoundException("Holding " + id + " not found");
        }
        existing.quantity = input.quantity;
        existing.averagePrice = input.averagePrice;
        return existing;            // changes are flushed when the transaction commits
    }

    // DELETE /api/holdings/42
    @DELETE
    @Path("/{id}")
    @Transactional
    public Response delete(@RestPath Long id) {
        boolean deleted = Holding.deleteById(id);
        return deleted ? Response.noContent().build()
                : Response.status(Response.Status.NOT_FOUND).build();
    }
}