package org.acme.graphql;

import jakarta.inject.Inject;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.acme.entity.Holding;
import org.eclipse.microprofile.graphql.Description;
import org.eclipse.microprofile.graphql.GraphQLApi;
import org.eclipse.microprofile.graphql.Source;
import org.eclipse.microprofile.rest.client.inject.RestClient;

@GraphQLApi
public class QuoteResolver {

    @Inject
    @RestClient
    MarketDataClient marketData;

    @Description("Harga pasar terakhir (batch)")
    public List<Quote> quote(@Source List<Holding> holdings) {
        String symbols = holdings.stream()
                .map(h -> h.symbol.trim().toUpperCase())
                .distinct()
                .collect(Collectors.joining(","));

        Map<String, Quote> bySymbol = marketData.getQuotes(symbols).stream()
                .collect(Collectors.toMap(q -> q.symbol.toUpperCase(), Function.identity(), (a, b) -> a));

        // Jumlah dan urutan hasil HARUS sama dengan list input
        return holdings.stream()
                .map(h -> bySymbol.get(h.symbol.trim().toUpperCase()))
                .toList();
    }
}


//package org.acme.graphql;
//
//import jakarta.inject.Inject;
//import org.acme.entity.Holding;
//import org.eclipse.microprofile.graphql.Description;
//import org.eclipse.microprofile.graphql.GraphQLApi;
//import org.eclipse.microprofile.graphql.Source;
//import org.eclipse.microprofile.rest.client.inject.RestClient;
//
//@GraphQLApi
//public class QuoteResolver {
//
//    @Inject
//    @RestClient
//    MarketDataClient marketData;
//
//    @Description("Harga pasar terakhir")
//    public Quote quote(@Source Holding holding) {
//        return marketData.getQuote(holding.symbol);
//    }
//}