/*
 * Gastecom - pestaña "Teclado" fija en la barra inferior, igual que en el 3CX
 * de referencia. No sustituye a la pantalla de "+" de Llamadas (StartCallFragment),
 * que sigue igual para buscar contacto o iniciar llamada de grupo.
 */
package org.linphone.ui.main.dialpad.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.UiThread
import androidx.lifecycle.ViewModelProvider
import org.linphone.R
import org.linphone.core.tools.Log
import org.linphone.databinding.DialpadListFragmentBinding
import org.linphone.ui.main.dialpad.viewmodel.DialpadViewModel
import org.linphone.ui.main.fragment.AbstractMainFragment

@UiThread
class DialpadListFragment : AbstractMainFragment() {
    companion object {
        private const val TAG = "[Dialpad List Fragment]"
    }

    private lateinit var binding: DialpadListFragmentBinding

    private lateinit var dialpadViewModel: DialpadViewModel

    override fun onDefaultAccountChanged() {
        Log.i("$TAG Default account changed")
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        binding = DialpadListFragmentBinding.inflate(layoutInflater)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dialpadViewModel = ViewModelProvider(this)[DialpadViewModel::class.java]

        binding.lifecycleOwner = viewLifecycleOwner
        binding.viewModel = dialpadViewModel

        // AbstractMainFragment related

        dialpadViewModel.title.value = getString(R.string.bottom_navigation_dialpad_label)
        setViewModel(dialpadViewModel)
        initViews(
            binding.slidingPaneLayout,
            binding.topBar,
            binding.bottomNavBar,
            R.id.dialpadListFragment
        )
    }
}
