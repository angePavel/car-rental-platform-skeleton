package com.carrental.platform.shared.domain.pagination;

import com.carrental.platform.shared.domain.exception.InvalidPageQueryException;

/**
 * Demande de page : numéro (à partir de 0) et taille.
 *
 * ⚠️ Type du domaine, volontairement indépendant de Spring Data (Pageable) :
 * les ports des modules restent sans détail technique, comme le reste du domaine.
 * La traduction vers Spring Data se fait dans les adapters de persistance.
 */
public record PageQuery(int page, int size) {

    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;

    public PageQuery {
        if (page < 0) {
            throw new InvalidPageQueryException("Le numéro de page doit être positif ou nul (reçu : " + page + ")");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new InvalidPageQueryException(
                    "La taille de page doit être comprise entre 1 et " + MAX_SIZE + " (reçu : " + size + ")");
        }
    }
}
