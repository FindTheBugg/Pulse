package com.example.pulse.ui.settings

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.example.pulse.R
import com.example.pulse.data.TrackRepository
import com.example.pulse.databinding.FragmentSettingsBinding
import com.example.pulse.ui.common.showMessage
import com.example.pulse.update.UpdateViewModel
import kotlinx.coroutines.launch

class SettingsFragment : Fragment(R.layout.fragment_settings) {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!
    private val updateViewModel: UpdateViewModel by activityViewModels()
    private val repository by lazy { TrackRepository(requireContext()) }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentSettingsBinding.bind(view)

        binding.btnClearLibrary.setOnClickListener {
            showClearConfirmation()
        }
        binding.btnCheckUpdate.setOnClickListener {
            viewLifecycleOwner.lifecycleScope.launch {
                updateViewModel.checkForUpdate()
            }
        }

        binding.releasesButton.setOnClickListener {
            parentFragmentManager
                .beginTransaction()
                .replace(R.id.fragmentContainer, InfoFragment())
                .addToBackStack(null)
                .commit()
        }
    }

    private fun showClearConfirmation() {
        AlertDialog.Builder(requireContext())
            .setTitle("Очистить библиотеку треков?")
            .setMessage("Вы уверены что хотите удалить ВСЕ треки?")
            .setPositiveButton("Удалить") { _, _ -> clearLibrary() }
            .setNegativeButton("Нинада", null)
            .show()
    }

    private fun clearLibrary() {
        val context = requireContext()

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                repository.clearAll()
                showMessage("Библиотека очищена")
            } catch (e: Exception) {
                showMessage("Не удалось очистить библиотеку")
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}