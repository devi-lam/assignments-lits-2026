package org.acme.market;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;
import org.jboss.resteasy.reactive.RestPath;

import java.math.BigDecimal;

@Path("/quote")
@RegisterRestClient(configKey = "market-data")
@Produces(MediaType.APPLICATION_JSON)
public interface MarketDataClient {

    @GET
    @Path("/{symbol}")
    Quote quote(@RestPath String symbol);

    record Quote(String symbol, BigDecimal price) {}
}
