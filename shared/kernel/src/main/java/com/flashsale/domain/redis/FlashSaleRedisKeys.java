package com.flashsale.domain.redis;

public final class FlashSaleRedisKeys {

    private static final String SLOT_PREFIX = "FS:SLOT:";
    private static final String USER_PREFIX = "FS:USER:";

    public static final String USER_BALANCE = USER_PREFIX + "BALANCE";

    private FlashSaleRedisKeys() {
    }

    public static String slotSold(String slotId) {
        return SLOT_PREFIX + slotId + ":SOLD";
    }

    public static String slotLimit(String slotId) {
        return SLOT_PREFIX + slotId + ":LIMIT";
    }

    public static String slotWarmed(String slotId) {
        return SLOT_PREFIX + slotId + ":WARMED";
    }

    public static String userQuota(String userId) {
        return USER_PREFIX + "QUOTA:" + userId;
    }
}
