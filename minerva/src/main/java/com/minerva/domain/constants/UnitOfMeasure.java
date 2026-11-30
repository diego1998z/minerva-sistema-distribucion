package com.minerva.domain.constants;

/** Commercial unit used to interpret the quantity of a sellable SKU. */
public enum UnitOfMeasure {
    UNIDAD,
    KG,
    G,
    L,
    ML,
    BOTELLA,
    CAJA,
    PAQUETE,
    SACO;

    /**
     * Indicates whether the commercial unit can be expressed as a fraction.
     * Packages and other countable presentations always represent whole SKUs.
     */
    public boolean allowsFractionalQuantity() {
        return switch (this) {
            case KG, G, L, ML -> true;
            default -> false;
        };
    }

    public static UnitOfMeasure legacyDefault(SaleType saleType) {
        return SaleType.GRANEL.equals(saleType) ? KG : UNIDAD;
    }
}
