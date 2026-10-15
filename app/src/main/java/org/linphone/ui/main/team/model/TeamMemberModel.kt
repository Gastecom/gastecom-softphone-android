/*
 * Gastecom - pestaña "Equipo" (BLF), igual que en el softphone de PC.
 *
 * Un compañero configurado en la sección "gastecom_team" del aprovisionamiento
 * (ver TeamListViewModel), con su estado de llamada en vivo (BLF, RFC 4235
 * Event:dialog).
 */
package org.linphone.ui.main.team.model

import androidx.annotation.DrawableRes
import androidx.lifecycle.MutableLiveData
import org.linphone.R
import org.linphone.utils.AppUtils

class TeamMemberModel(
    val ext: String,
    val name: String,
    val address: String
) {
    val displayName: String = name.ifEmpty { ext }

    val stateLabel = MutableLiveData<String>(
        AppUtils.getString(R.string.team_member_state_unknown)
    )

    @DrawableRes
    val stateIconRes = MutableLiveData<Int>(R.drawable.led_not_registered)

    // dialog-info (RFC 4235): terminated=libre, confirmed/early/proceeding/trying=en llamada.
    fun updateState(dialogState: String) {
        val (label, icon) = when (dialogState) {
            "terminated" -> AppUtils.getString(R.string.team_member_state_free) to
                R.drawable.led_online
            "confirmed", "early", "proceeding", "trying" ->
                AppUtils.getString(R.string.team_member_state_in_call) to R.drawable.led_away
            else -> AppUtils.getString(R.string.team_member_state_unknown) to
                R.drawable.led_not_registered
        }
        stateLabel.postValue(label)
        stateIconRes.postValue(icon)
    }
}
