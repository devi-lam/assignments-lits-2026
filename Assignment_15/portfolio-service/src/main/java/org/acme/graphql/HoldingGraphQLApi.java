package org.acme.graphql;

import jakarta.transaction.Transactional;
import org.acme.entity.Holding;
import org.acme.entity.Portfolio;
import org.eclipse.microprofile.graphql.*;

import java.util.List;

@GraphQLApi
public class HoldingGraphQLApi {

    @Query("holdings")
    @Description("List holdings, optionally filtered by portfolio name")
    public List<Holding> holdings(@Name("portfolio") String portfolio) {
        if (portfolio == null || portfolio.isBlank()) {
            return Holding.listAll();
        }
        return Holding.findByPortfolio(portfolio);
    }

    @Query("holding")
    @Description("Find one holding by id")
    public Holding holding(@Name("id") @NonNull Long id) {
        return Holding.findById(id);
    }

    @Mutation("openHolding")
    @Description("Create a new holding")
    @Transactional
    public Holding openHolding(@Name("input") @NonNull HoldingInput input) throws GraphQLException {
        if (input.quantity <= 0) {
            throw new GraphQLException("quantity harus > 0");
        }
        Portfolio portfolio = Portfolio.find("name", input.portfolioName).firstResult();
        if (portfolio == null) {
            throw new GraphQLException("Portfolio tidak ditemukan: " + input.portfolioName);
        }
        Holding h = new Holding();
        h.portfolio = portfolio;
        h.symbol = input.symbol.trim().toUpperCase();
        h.quantity = input.quantity;
        h.purchasePrice = input.purchasePrice;
        h.persist();
        return h;
    }

    @Mutation("closeHolding")
    @Description("Delete a holding; returns true if something was deleted")
    @Transactional
    public boolean closeHolding(@Name("id") @NonNull Long id) {
        return Holding.deleteById(id);
    }
}