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
package org.linphone.ui.main.dialpad.viewmodel

import androidx.annotation.UiThread
import androidx.lifecycle.MutableLiveData
import org.linphone.LinphoneApplication.Companion.coreContext
import org.linphone.core.tools.Log
import org.linphone.ui.main.history.model.NumpadModel
import org.linphone.ui.main.viewmodel.AbstractMainViewModel
import org.linphone.utils.LinphoneUtils

// Gastecom: pestaña "Teclado" fija en la barra inferior, igual que en el 3CX
// de referencia. Reutiliza el mismo NumpadModel y grid de teclas que ya usaba
// StartCallViewModel/start_call_numpad_bottom_sheet.xml -no se toca esa
// pantalla, que sigue sirviendo para buscar contacto o iniciar llamada de
// grupo desde el "+" de Llamadas-, pero aquí el teclado está siempre visible
// en vez de desplegarse en un bottom sheet.
@UiThread
class DialpadViewModel
    @UiThread
    constructor() : AbstractMainViewModel() {
    companion object {
        private const val TAG = "[Dialpad ViewModel]"
    }

    val dialedNumber = MutableLiveData<String>()

    val numpadModel: NumpadModel

    init {
        dialedNumber.value = ""

        numpadModel = NumpadModel(
            false,
            { digit -> // onDigitClicked
                dialedNumber.value = "${dialedNumber.value.orEmpty()}$digit"
            },
            { // onVoicemailClicked
                coreContext.postOnCoreThread {
                    val account = LinphoneUtils.getDefaultAccount()
                    val voicemailAddress = account?.params?.voicemailAddress
                    if (voicemailAddress != null) {
                        Log.i("$TAG Calling voicemail URI [${voicemailAddress.asStringUriOnly()}]")
                        coreContext.startCall(voicemailAddress)
                    } else {
                        Log.w("$TAG No voicemail URI configured for current account, nothing to do")
                    }
                }
            },
            { // onBackspaceClicked
                val current = dialedNumber.value.orEmpty()
                if (current.isNotEmpty()) {
                    dialedNumber.value = current.dropLast(1)
                }
            },
            { // onCallClicked
                val number = dialedNumber.value.orEmpty()
                if (number.isNotEmpty()) {
                    Log.i("$TAG Using dialpad to call [$number]")
                    coreContext.postOnCoreThread { core ->
                        val address = core.interpretUrl(
                            number,
                            LinphoneUtils.applyInternationalPrefix()
                        )
                        if (address != null) {
                            Log.i("$TAG Calling [${address.asStringUriOnly()}]")
                            coreContext.startAudioCall(address)
                            dialedNumber.postValue("")
                        } else {
                            Log.e("$TAG Failed to parse [$number] as SIP address")
                        }
                    }
                }
            },
            { // onTransferCallClicked - not applicable here, transfer icon is hidden
            },
            { // onClearClicked
                dialedNumber.value = ""
            }
        )
    }
}
