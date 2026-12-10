package com.licensis.notaire.domain.item;

/**
 * Classification of a budget item (CU45, CU71).
 * {@code NORMAL} is the default when an item does not specify a type.
 * The stored names are the enum constants ({@code @Enumerated(EnumType.STRING)}).
 */
public enum TypeItem {
    NORMAL,
    DESCUENTO,
    RECARGO
}
