/*
 * Gastecom - pestaña "Equipo" (BLF), igual que en el softphone de PC.
 */
package org.linphone.ui.main.team.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.UiThread
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import org.linphone.R
import org.linphone.core.tools.Log
import org.linphone.databinding.TeamListFragmentBinding
import org.linphone.ui.main.fragment.AbstractMainFragment
import org.linphone.ui.main.team.adapter.TeamListAdapter
import org.linphone.ui.main.team.viewmodel.TeamListViewModel
import org.linphone.utils.Event

@UiThread
class TeamListFragment : AbstractMainFragment() {
    companion object {
        private const val TAG = "[Team List Fragment]"
    }

    private lateinit var binding: TeamListFragmentBinding

    private lateinit var listViewModel: TeamListViewModel

    private lateinit var adapter: TeamListAdapter

    override fun onDefaultAccountChanged() {
        Log.i("$TAG Default account changed, reloading team members and subscriptions")
        listViewModel.reload()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        adapter = TeamListAdapter()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = TeamListFragmentBinding.inflate(layoutInflater)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        listViewModel = ViewModelProvider(this)[TeamListViewModel::class.java]

        binding.lifecycleOwner = viewLifecycleOwner
        binding.viewModel = listViewModel

        binding.teamList.setHasFixedSize(true)
        binding.teamList.layoutManager = LinearLayoutManager(requireContext())
        binding.teamList.adapter = adapter
        binding.teamList.outlineProvider = outlineProvider
        binding.teamList.clipToOutline = true

        adapter.memberCallClickedEvent.observe(viewLifecycleOwner) {
            it.consume { model ->
                Log.i("$TAG Calling team member [${model.ext}]")
                listViewModel.callMember(model)
            }
        }

        adapter.memberMessageClickedEvent.observe(viewLifecycleOwner) {
            it.consume { model ->
                Log.i("$TAG Messaging team member [${model.ext}]")
                listViewModel.messageMember(model)
            }
        }

        listViewModel.members.observe(viewLifecycleOwner) {
            adapter.submitList(it)
        }

        listViewModel.goToConversationEvent.observe(viewLifecycleOwner) {
            it.consume { conversationId ->
                Log.i("$TAG Going to conversation [$conversationId]")
                sharedViewModel.showConversationEvent.value = Event(conversationId)
                sharedViewModel.navigateToConversationsEvent.value = Event(true)
            }
        }

        // AbstractMainFragment related

        listViewModel.title.value = getString(R.string.bottom_navigation_team_label)
        setViewModel(listViewModel)
        initViews(
            binding.slidingPaneLayout,
            binding.topBar,
            binding.bottomNavBar,
            R.id.teamListFragment
        )
    }
}
