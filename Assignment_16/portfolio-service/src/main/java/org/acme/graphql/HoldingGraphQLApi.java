package org.acme.graphql;

import jakarta.transaction.Transactional;
import org.acme.entity.Holding;
import org.acme.trading.Portfolio;
import org.eclipse.microprofile.graphql.*;

import java.math.BigDecimal;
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
            portfolio = new Portfolio();
            portfolio.name = input.portfolioName;
            portfolio.owner = "system";
            portfolio.persist();
        }
        BigDecimal price = input.purchasePrice != null
                ? input.purchasePrice
                : input.averagePrice;
        if (price == null) {
            throw new GraphQLException("purchasePrice atau averagePrice harus diisi");
        }
        Holding h = new Holding();
        h.portfolio = portfolio;
        h.portfolioName = input.portfolioName;
        h.symbol = input.symbol.trim().toUpperCase();
        h.quantity = input.quantity;
        h.purchasePrice = price;
        h.averagePrice = price;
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