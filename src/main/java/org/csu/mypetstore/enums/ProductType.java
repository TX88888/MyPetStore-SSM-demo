package org.csu.mypetstore.enums;

import org.csu.mypetstore.exception.BadRequestException;

public enum ProductType {

    ALL(null),
    PETS("_PETS"),
    SUPPLIES("_SUPPLIES");

    private final String codeSuffix;

    ProductType(String codeSuffix) {
        this.codeSuffix = codeSuffix;
    }

    public boolean isAll() {
        return this == ALL;
    }

    public boolean matchesChildCode(String categoryCode) {
        return !isAll() && categoryCode != null && categoryCode.endsWith(codeSuffix);
    }

    public static ProductType fromParam(String raw) {
        if (raw == null || raw.isBlank()) {
            return ALL;
        }
        for (ProductType type : values()) {
            if (type.name().equals(raw)) {
                return type;
            }
        }
        throw new BadRequestException("productType 只接受 ALL、PETS、SUPPLIES");
    }
}
