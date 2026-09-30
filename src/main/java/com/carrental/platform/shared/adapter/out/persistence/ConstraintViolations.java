package com.carrental.platform.shared.adapter.out.persistence;

import org.springframework.dao.DataIntegrityViolationException;

/**
 * Identifie la contrainte de base de données violée par une écriture.
 *
 * Utilisé par les adapters de persistance pour traduire une violation de contrainte
 * (erreur technique) en exception métier du module (ex. email déjà utilisé),
 * dans le cas où deux requêtes concurrentes passent toutes les deux la vérification
 * préalable du service et que c'est la base qui tranche.
 *
 * ⚠️ On cherche le nom de la contrainte dans les messages de la chaîne de causes :
 * PostgreSQL l'y indique toujours entre guillemets, pour tous les types de contrainte
 * (unique, exclusion, clé étrangère…), sans dépendre du driver à la compilation.
 */
public final class ConstraintViolations {

    private ConstraintViolations() {
    }

    public static boolean isViolationOf(DataIntegrityViolationException exception, String constraintName) {
        String quotedName = "\"" + constraintName + "\"";
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause.getMessage() != null && cause.getMessage().contains(quotedName)) {
                return true;
            }
            if (cause.getCause() == cause) {
                break;
            }
        }
        return false;
    }
}
