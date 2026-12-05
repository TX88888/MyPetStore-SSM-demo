package org.csu.mypetstore.enums;

import org.csu.mypetstore.exception.BadRequestException;

public enum ProductSort {

    DEFAULT,
    PRICE_ASC,
    PRICE_DESC,
    NEWEST;

    public static ProductSort fromParam(String raw) {
        if (raw == null || raw.isBlank()) {
            return DEFAULT;
        }
        for (ProductSort sort : values()) {
            if (sort.name().equals(raw)) {
                return sort;
            }
        }
        throw new BadRequestException("sort 只接受 DEFAULT、PRICE_ASC、PRICE_DESC、NEWEST");
    }
}
