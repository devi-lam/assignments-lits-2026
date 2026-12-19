package org.acme.graphql;

import org.eclipse.microprofile.graphql.Description;

import java.math.BigDecimal;

//@Description("A market price for a symbol")
//public record Quote(String symbol, BigDecimal price) {}

import org.eclipse.microprofile.graphql.Description;

@Description("Harga pasar terakhir sebuah simbol")
public class Quote {
    public String symbol;
    public BigDecimal price;
}