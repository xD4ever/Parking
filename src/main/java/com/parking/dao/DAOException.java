package com.parking.dao;

import java.sql.SQLException;

/** Erreur technique d'accès à la base (enveloppe une SQLException). Responsable : Youssef */
public class DAOException extends RuntimeException {
    public DAOException(SQLException cause) {
        super(cause.getMessage(), cause);
    }

    /** Code SQLSTATE PostgreSQL (ex : 23P01 = violation de contrainte d'exclusion, 40001 = conflit de sérialisation). */
    public String getSqlState() {
        return ((SQLException) getCause()).getSQLState();
    }
}
