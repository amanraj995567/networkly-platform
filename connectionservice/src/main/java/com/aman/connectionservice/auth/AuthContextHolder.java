
package com.aman.connectionservice.auth;

import com.aman.connectionservice.exception.UnauthorizedException;

public class AuthContextHolder {

    private static final ThreadLocal<Long> USER_ID_HOLDER = new ThreadLocal<>();

    private AuthContextHolder() {
        // Prevent object creation
    }

    public static void setUserId(Long userId) {
        USER_ID_HOLDER.set(userId);
    }

    public static Long getUserId() {
        return USER_ID_HOLDER.get();
    }

    /**
     * Returns the authenticated user's id, or throws if the request carried no X-User-Id
     * (e.g. it bypassed the gateway). Use this in endpoints that act on behalf of a user.
     */
    public static Long requireUserId() {
        Long userId = USER_ID_HOLDER.get();
        if (userId == null) {
            throw new UnauthorizedException("Missing authenticated user");
        }
        return userId;
    }

    public static void clear() {
        USER_ID_HOLDER.remove();
    }
}
