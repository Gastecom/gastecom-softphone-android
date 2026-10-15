/*
 * Copyright (c) 2010-2023 Belledonne Communications SARL.
 *
 * This file is part of linphone-android
 * (see https://www.linphone.org).
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses/>.
 */
package org.linphone.utils

import android.net.Uri
import org.linphone.core.tools.Log

/**
 * Decide de que origenes se acepta reaprovisionar la cuenta SIP.
 *
 * Hay DOS puertas de entrada al aprovisionamiento remoto, y las dos acaban en
 * `core.provisioningUri`:
 *   1. el esquema `linphone-config://`, declarado BROWSABLE en el manifiesto,
 *      con lo que lo dispara cualquier web, SMS o iframe  -> MainActivity
 *   2. el escaneo de un codigo QR                          -> QrCodeViewModel
 *
 * La comprobacion vive aqui, en un solo sitio, para que no se arregle una via y
 * se olvide la otra: fue exactamente lo que paso en la primera correccion.
 *
 * Nuestros QR legitimos los genera el portal de provisioning apuntando a estos
 * dominios, asi que la lista blanca no estorba al uso normal.
 */
object ProvisioningGuard {
    private const val TAG = "[Provisioning Guard]"

    // Comprobado por DNS el 2026-08-01 antes de fijar esta lista:
    //   sbcsoftphone.gastecom.es -> 51.92.197.34   = el SBC. Es la que usa el
    //                                                portal (BASE_URL) y la que
    //                                                llevan dentro los QR.
    //
    // Se quito sbcgastecom.gastecom.es: resolvia a 82.223.212.145, la MISMA IP
    // que gastecom.es, o sea el hosting de la web corporativa. No es el SBC (de
    // hecho Caddy nunca llego a tener certificado para ese nombre). Tenerla aqui
    // significaba aceptar aprovisionamiento desde cualquier fichero que alguien
    // lograra subir a la web publica, que es justo lo que esta lista evita.
    //
    // Se quito provisioning.gastecom.es el 2026-08-06: apuntaba al Pi antiguo
    // (185.179.185.209), confirmado por Izan que ya no esta en uso, y verificado
    // que ese Pi no tiene ningun contenedor de provisioning corriendo (no
    // respondería aunque algo lo intentara). Menos superficie de aprovisionamiento
    // aceptada = menos sitios desde los que repuntar la flota.
    private val allowedHosts = listOf(
        "sbcsoftphone.gastecom.es"
    )

    /**
     * Es lista de permitidos, no de prohibidos: lo que no se reconoce se rechaza.
     *
     * Se exige HTTPS ademas del dominio. El XML de aprovisionamiento lleva dentro
     * la contrasena SIP, y `getRemoteProvisioningUrlFromUri()` deja pasar tanto
     * `http://` como `file://` tal cual (LinphoneUtils.kt:75-76).
     */
    fun isAllowed(url: String): Boolean {
        return try {
            val parsed = Uri.parse(url)
            val host = parsed.host?.lowercase().orEmpty()
            val esHttps = parsed.scheme?.lowercase() == "https"
            esHttps && allowedHosts.any { host == it }
        } catch (e: Exception) {
            Log.e("$TAG Couldn't parse host from [${redactToken(url)}]: $e")
            false
        }
    }

    private val tokenRegex = Regex("/config/[^\\s\\]\\[\"'&?#<]+")

    /**
     * Gastecom (2026-10-14): tapa el token de /config/<token> antes de escribir
     * una URL de aprovisionamiento en el log. Ese token da acceso al XML con
     * las credenciales SIP del terminal.
     */
    fun redactToken(text: Any?): String {
        return text?.toString().orEmpty().replace(tokenRegex, "/config/***")
    }

    /** Traza el rechazo con el origen concreto, para poder investigarlo despues. */
    fun logRejected(url: String, via: String) {
        Log.e(
            "$TAG SEGURIDAD: origen de aprovisionamiento no permitido, se descarta [${redactToken(url)}] (via $via)"
        )
    }
}
