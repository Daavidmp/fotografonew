package com.photographynow.references.domain;

/** La acción es de gestión (instructor o administrador) y quien la pide no lo es. */
public class StaffOnlyException extends RuntimeException {

    public StaffOnlyException() {
        super("Solo el profesorado o la administración puede gestionar referencias");
    }
}
