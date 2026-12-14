package org.acme.market;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.faulttolerance.CircuitBreaker;
import org.eclipse.microprofile.faulttolerance.Fallback;
import org.eclipse.microprofile.faulttolerance.Retry;
import org.eclipse.microprofile.faulttolerance.Timeout;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;

import java.math.BigDecimal;

@ApplicationScoped
public class PriceService {

    private static final Logger LOG = Logger.getLogger(PriceService.class);

    @Inject
    @RestClient
    MarketDataClient client;

    @Timeout(2000)
    @Retry(maxRetries = 2, delay = 200, jitter = 100)
    @CircuitBreaker(requestVolumeThreshold = 4, failureRatio = 0.5,
            delay = 10000, successThreshold = 2)
    @Fallback(fallbackMethod = "fallbackPrice")
    public BigDecimal price(String symbol) {
        LOG.infof("Calling market-data for %s", symbol);
        return client.quote(symbol).price();
    }

    BigDecimal fallbackPrice(String symbol) {
        LOG.warnf("Fallback for %s", symbol);
        return BigDecimal.ZERO;
    }
}