package com.manacommunity.api.booking.security;

import com.manacommunity.common.exception.UnauthorizedActionException;
import com.manacommunity.common.model.Community;
import com.manacommunity.common.user.model.AppUser;

public final class BookingTenantSupport {

    private BookingTenantSupport() {}

    public static boolean isSuperAdmin(AppUser actor) {
        return actor != null && "SUPER_ADMIN".equalsIgnoreCase(actor.getRole());
    }

    public static boolean isCommunityManager(AppUser actor) {
        if (actor == null || actor.getRole() == null) return false;
        String r = actor.getRole().toUpperCase();
        return "SUPER_ADMIN".equals(r) || "ADMIN".equals(r) || "COMMUNITY_ADMIN".equals(r)
                || "FACILITY_MANAGER".equals(r) || "ESTATE_MANAGER".equals(r);
    }

    public static void verifySameCommunity(AppUser actor, Community recordCommunity, String resourceName) {
        if (actor == null) {
            throw new UnauthorizedActionException("Authentication required");
        }
        if (isSuperAdmin(actor)) {
            return;
        }
        Long actorCommunityId = actor.getCommunity() != null ? actor.getCommunity().getId() : null;
        Long recordCommunityId = recordCommunity != null ? recordCommunity.getId() : null;
        if (actorCommunityId == null || !actorCommunityId.equals(recordCommunityId)) {
            throw new UnauthorizedActionException("Access denied: " + resourceName + " belongs to another community");
        }
    }
}
