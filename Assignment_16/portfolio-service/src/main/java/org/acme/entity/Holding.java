package org.acme.entity;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;

import java.math.BigDecimal;
import java.util.List;

@Entity
public class Holding extends PanacheEntity {
    public String symbol;
    public long quantity;
    public BigDecimal purchasePrice;

    @ManyToOne
    public Portfolio portfolio;

    public static List<Holding> findByPortfolio(String portfolioName) {
        return find("portfolio.name", portfolioName).list();
    }

    public BigDecimal costBasis() {
        return purchasePrice.multiply(BigDecimal.valueOf(quantity));
    }
}
