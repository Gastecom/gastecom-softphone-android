/*
 * Gastecom (2026-10-15): numeros de emergencia.
 *
 * Segun la CNMC, el servicio de softphone de Gastecom no puede cursar llamadas
 * a emergencias (no garantiza localizacion ni continuidad). En vez de enviarlas
 * por SIP, la app abre el marcador del telefono con el numero ya puesto para
 * que el usuario llame por la linea movil convencional.
 *
 * Misma lista en iOS (EmergencyNumbers.swift), en PC (Utils::isEmergencyNumber)
 * y en el SBC (kamailio.cfg). Si se cambia aqui, cambiarla en los cuatro sitios.
 */
package org.linphone.utils

import org.linphone.core.Address

object EmergencyNumbers {
    // 112 europeo + servicios de emergencia en España (088: Ertzaintza).
    private val numbers = setOf("112", "091", "092", "061", "062", "080", "085", "088")

    /** Devuelve el numero de emergencia normalizado si lo es, o null. */
    fun match(address: Address?): String? {
        return match(address?.username)
    }

    fun match(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val user = raw.trim().removePrefix("tel:").removePrefix("sip:")
            .substringBefore('@').substringBefore(';')
        // Solo numeros (con separadores). Sin esto, "a1b1c2" daria "112".
        if (user.any { !(it.isDigit() || it in "+ -.()") }) return null
        var digits = user.filter { it.isDigit() || it == '+' }
        digits = when {
            digits.startsWith("+34") -> digits.removePrefix("+34")
            digits.startsWith("0034") -> digits.removePrefix("0034")
            else -> digits
        }
        return if (digits in numbers) digits else null
    }
}
