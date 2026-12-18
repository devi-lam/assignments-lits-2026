package org.acme.graphql;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

import jakarta.ws.rs.QueryParam;
import java.util.List;

@RegisterRestClient(configKey = "market-data")
@Path("/api/prices")
@Produces(MediaType.APPLICATION_JSON)
public interface MarketDataClient {

    @GET
    @Path("/{symbol}")
    Quote getQuote(@PathParam("symbol") String symbol);

    @GET
    List<Quote> getQuotes(@QueryParam("symbols") String symbols);
}