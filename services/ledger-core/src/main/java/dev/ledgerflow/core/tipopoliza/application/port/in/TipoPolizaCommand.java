package dev.ledgerflow.core.tipopoliza.application.port.in;

/** @param keepDescripcion on update, keep the current descripcion because none was submitted */
public record TipoPolizaCommand(String tipo, String descripcion, boolean keepDescripcion) {
}
