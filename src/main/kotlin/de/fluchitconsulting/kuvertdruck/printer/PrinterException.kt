package de.fluchitconsulting.kuvertdruck.printer

/** Drucken oder Zeigen über ein Programm des Systems ist gescheitert; die Meldung ist für den Benutzer. */
class PrinterException(message: String) : RuntimeException(message)
