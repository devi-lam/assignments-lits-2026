package org.acme.market;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;
import org.jboss.resteasy.reactive.RestPath;

import java.math.BigDecimal;
import io.quarkus.oidc.client.filter.OidcClientFilter;

@RegisterRestClient(configKey = "market-data")
@Path("/api/prices")
@Produces(MediaType.APPLICATION_JSON)

@OidcClientFilter
public interface MarketDataClient {

    record Quote(String symbol, BigDecimal price) {}

    @GET
    @Path("/{symbol}")
    Quote quote(@RestPath String symbol);
}