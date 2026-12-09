package com.eyagassab.patipro.data.entity;

/** Avancement d'une commande. Stocké en base sous forme de texte (nom de la constante). */
public enum OrderStatus {
    /** À préparer. */
    A_PREPARER,
    /** Prête, en attente de livraison. */
    PRET,
    /** Livrée à la cliente. */
    LIVRE
}
