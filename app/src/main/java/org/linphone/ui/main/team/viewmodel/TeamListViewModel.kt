/*
 * Gastecom - pestaña "Equipo" (BLF), igual que en el softphone de PC.
 *
 * Lee la sección "gastecom_team" del XML de aprovisionamiento (mismo formato
 * que ya sirve el portal para PC: member_N = "ext|nombre") y suscribe
 * Event:dialog (RFC 4235, BLF real) por cada miembro con la API de bajo nivel
 * Core.createSubscribe() - el Friend normal del SDK solo sabe Event:presence,
 * y ese lo rechaza IvozProvider (489 Bad Event). Ver la memoria
 * softphone-blf-equipo-20260819 para el detalle completo, ya verificado en
 * el softphone de PC contra el mismo SBC.
 */
package org.linphone.ui.main.team.viewmodel

import androidx.annotation.UiThread
import androidx.annotation.WorkerThread
import androidx.lifecycle.MutableLiveData
import org.linphone.LinphoneApplication.Companion.coreContext
import org.linphone.R
import org.linphone.core.ChatRoom
import org.linphone.core.Conference
import org.linphone.core.Content
import org.linphone.core.Core
import org.linphone.core.Event
import org.linphone.core.EventListenerStub
import org.linphone.core.Factory
import org.linphone.core.tools.Log
import org.linphone.ui.main.team.model.TeamMemberModel
import org.linphone.ui.main.viewmodel.AbstractMainViewModel
import org.linphone.utils.AppUtils
import org.linphone.utils.Event as UtilsEvent
import org.linphone.utils.LinphoneUtils

class TeamListViewModel
    @UiThread
    constructor() : AbstractMainViewModel() {
    companion object {
        private const val TAG = "[Team List ViewModel]"

        // IvozProvider respondio 423 Interval Too Brief / Min-Expires: 1800
        // al primer intento con 600 (probado en vivo con el softphone de PC).
        private const val SUBSCRIBE_EXPIRES = 1800
    }

    val members = MutableLiveData<ArrayList<TeamMemberModel>>()

    val goToConversationEvent: MutableLiveData<UtilsEvent<String>> by lazy {
        MutableLiveData<UtilsEvent<String>>()
    }

    private var allMembers: List<TeamMemberModel> = emptyList()

    private val events = arrayListOf<Event>()

    init {
        coreContext.postOnCoreThread { core ->
            startSubscriptions(core)
        }
    }

    /**
     * Gastecom (2026-10-14): antes las suscripciones se creaban una sola vez, al
     * construirse el ViewModel. Si cambiaba la cuenta por defecto con la pantalla
     * abierta, se seguia con los miembros, el dominio y las suscripciones del
     * perfil anterior. Ahora se dan de baja y se vuelven a crear.
     */
    @UiThread
    fun reload() {
        coreContext.postOnCoreThread { core ->
            for (event in events) {
                event.terminate()
            }
            events.clear()
            startSubscriptions(core)
        }
    }

    @UiThread
    override fun onCleared() {
        super.onCleared()

        coreContext.postOnCoreThread {
            for (event in events) {
                event.terminate()
            }
            events.clear()
        }
    }

    @UiThread
    override fun filter() {
        coreContext.postOnCoreThread {
            applyCurrentFilter()
        }
    }

    @WorkerThread
    private fun applyCurrentFilter() {
        val filter = currentFilter.trim().lowercase()
        val filtered = if (filter.isEmpty()) {
            allMembers
        } else {
            allMembers.filter {
                it.displayName.lowercase().contains(filter) || it.ext.contains(filter)
            }
        }
        members.postValue(ArrayList(filtered))
    }

    @WorkerThread
    private fun startSubscriptions(core: Core) {
        val domain = core.defaultAccount?.params?.domain ?: "sbcsoftphone.gastecom.es"

        val list = arrayListOf<TeamMemberModel>()
        var index = 0
        while (true) {
            val raw = core.config.getString("gastecom_team", "member_$index", "").orEmpty()
            if (raw.isEmpty()) break
            val separator = raw.indexOf('|')
            if (separator == -1) {
                index++
                continue
            }
            val ext = raw.substring(0, separator).trim()
            val name = raw.substring(separator + 1).trim()
            if (ext.isNotEmpty()) {
                list.add(TeamMemberModel(ext, name, "sip:$ext@$domain"))
            }
            index++
        }

        Log.i("$TAG Found [${list.size}] team members in provisioning")
        allMembers = list
        applyCurrentFilter()

        for (memberModel in list) {
            val address = Factory.instance().createAddress(memberModel.address)
            if (address == null) {
                Log.w("$TAG Equipo: no se pudo interpretar la direccion de [${memberModel.ext}]")
                continue
            }

            val event = core.createSubscribe(address, "dialog", SUBSCRIBE_EXPIRES)
            event.addListener(object : EventListenerStub() {
                @WorkerThread
                override fun onNotifyReceived(ev: Event, content: Content?) {
                    val body = content?.utf8Text.orEmpty()
                    memberModel.updateState(parseDialogState(body))
                }
            })
            event.sendSubscribe(Factory.instance().createContent())
            events.add(event)
        }
    }

    @UiThread
    fun callMember(model: TeamMemberModel) {
        coreContext.postOnCoreThread {
            val address = Factory.instance().createAddress(model.address)
            if (address != null) {
                coreContext.startAudioCall(address)
            } else {
                Log.e("$TAG Failed to parse address [${model.address}] to call")
            }
        }
    }

    // Mismo patron que HistoryViewModel.goToConversation(), simplificado: los
    // compañeros de equipo son siempre del mismo dominio que la cuenta -se
    // construyen con ese dominio en startSubscriptions()-, así que no hace
    // falta la rama de dominio distinto que sí necesita un contacto cualquiera.
    @UiThread
    fun messageMember(model: TeamMemberModel) {
        coreContext.postOnCoreThread { core ->
            val account = core.defaultAccount ?: return@postOnCoreThread
            val remote = Factory.instance().createAddress(model.address)
            if (remote == null) {
                Log.e("$TAG Failed to parse address [${model.address}] to message")
                return@postOnCoreThread
            }

            val params = core.createConferenceParams(null)
            params.isChatEnabled = true
            params.isGroupEnabled = false
            params.subject = AppUtils.getString(R.string.conversation_one_to_one_hidden_subject)
            params.account = account

            val chatParams = params.chatParams ?: return@postOnCoreThread
            chatParams.ephemeralLifetime = 0

            if (account.params.instantMessagingEncryptionMandatory ||
                LinphoneUtils.isEndToEndEncryptedChatAvailable(core)
            ) {
                chatParams.backend = ChatRoom.Backend.FlexisipChat
                params.securityLevel = Conference.SecurityLevel.EndToEnd
            } else {
                chatParams.backend = ChatRoom.Backend.Basic
                params.securityLevel = Conference.SecurityLevel.None
            }

            val participants = arrayOf(remote)
            val localAddress = account.params.identityAddress
            val existingChatRoom = core.searchChatRoom(params, localAddress, null, participants)
            if (existingChatRoom != null) {
                Log.i("$TAG Found existing conversation with [${model.ext}], going to it")
                goToConversationEvent.postValue(
                    UtilsEvent(LinphoneUtils.getConversationId(existingChatRoom))
                )
                return@postOnCoreThread
            }

            Log.i("$TAG No existing conversation with [${model.ext}], creating it")
            val chatRoom = core.createChatRoom(params, participants)
            if (chatRoom != null) {
                Log.i("$TAG Conversation with [${model.ext}] successfully created")
                goToConversationEvent.postValue(
                    UtilsEvent(LinphoneUtils.getConversationId(chatRoom))
                )
            } else {
                Log.e("$TAG Failed to create 1-1 conversation with [${model.ext}]!")
                showRedToast(R.string.conversation_failed_to_create_toast, R.drawable.warning_circle)
            }
        }
    }

    @WorkerThread
    private fun parseDialogState(xml: String): String {
        val start = xml.indexOf("<state>")
        val end = xml.indexOf("</state>")
        if (start == -1 || end == -1 || end <= start) return "unknown"
        return xml.substring(start + "<state>".length, end).trim()
    }
}
