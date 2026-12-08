package com.gabriel.clavier;

/**
 * Services que le clavier fournit aux outils.
 * Implémenté par ClavierService.
 */
public interface OutilHost {
    /** Retourne le texte sélectionné dans le champ, ou null. */
    String getSelection();

    /** Remplace la sélection actuelle par le texte donné (ou l'insère au curseur). */
    void remplacerSelection(String texte);
}