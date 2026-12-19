package org.acme.security;

import java.util.Set;

public record UserView(String username, Set<TradingRole> roles) {
    public static UserView of(TradingUser user) {
        return new UserView(user.username, Set.copyOf(user.roles));
    }
}
