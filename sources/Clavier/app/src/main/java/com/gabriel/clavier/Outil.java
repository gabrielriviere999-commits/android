package com.gabriel.clavier;

import android.widget.LinearLayout;

/**
 * Contrat commun à tous les outils affichés dans une page du clavier.
 * Un outil sait : s'afficher, gérer ses actions, et se nettoyer.
 */
public interface Outil {
    /** Identifiant du bouton dans la barre d'outils, ex "TABLEAU_CSV". */
    String getIdentifiant();

    /** Titre affiché en haut de la page et sur le bouton de la barre. */
    String getTitre();

    /** Numéro de page attribué à cet outil. */
    int getNumeroPage();

    /** Construit l'interface de la page dans le conteneur fourni. */
    void afficherPage(LinearLayout contenuOutil);

    /**
     * Gère une action envoyée par ClavierService.
     * Retourne true si l'action concernait cet outil (elle est consommée).
     */
    boolean gererAction(String action);

    /** Libère les ressources (listeners, vues, etc.). */
    void nettoyer();
}